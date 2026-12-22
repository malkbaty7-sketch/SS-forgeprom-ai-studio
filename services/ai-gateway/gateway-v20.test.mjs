import assert from 'node:assert/strict';
import { once } from 'node:events';
import test from 'node:test';
import { createAccess, digest } from './access.mjs';
import { createPool, validateDatabaseUrl } from './db.mjs';
import { createGateway } from './gateway-http.mjs';
import { normalizeChatResponse, readBoundedJson } from './provider.mjs';
import { createStory, splitChapter } from './story.mjs';

// v2.0 — حدود ذاكرة/معدل، Pool موحد، حصة بعد التحقق، فهرس قابل للاستئناف.

test('database URL validation rejects NUL and non-postgres schemes', () => {
  assert.equal(validateDatabaseUrl('postgres://u:p@127.0.0.1:5432/db'), 'postgres://u:p@127.0.0.1:5432/db');
  assert.throws(() => validateDatabaseUrl('postgres://u:p@h/db\0evil'), /NUL/);
  assert.throws(() => validateDatabaseUrl('mysql://u:p@h/db'), /postgres/);
  assert.throws(() => validateDatabaseUrl(''), /DATABASE_URL/);
  assert.throws(() => validateDatabaseUrl('not a url'), /valid URL/);
});

test('unified pool has bounded size and timeouts without connecting', async () => {
  const pool = createPool('postgres://u:p@127.0.0.1:5432/db');
  try {
    assert.equal(pool.options.max, 8);
    assert.equal(pool.options.connectionTimeoutMillis, 2000);
    assert.equal(pool.options.statement_timeout, 5000);
  } finally {
    await pool.end();
  }
});

test('bounded JSON reader rejects oversized provider bodies', async () => {
  const big = new Response('x'.repeat(4096), { headers: { 'Content-Type': 'application/json' } });
  await assert.rejects(() => readBoundedJson(big, 1024), /too large/);
  const ok = new Response('{"a":1}', { headers: { 'Content-Type': 'application/json' } });
  assert.deepEqual(await readBoundedJson(ok, 1024), { a: 1 });
});

test('chat response normalization drops provider internals', () => {
  const normalized = normalizeChatResponse({
    id: 'chatcmpl-secret-shape',
    system_fingerprint: 'fp_x',
    choices: [{ message: { role: 'assistant', content: 'مرحبا' }, finish_reason: 'stop', logprobs: { x: 1 } }],
    usage: { prompt_tokens: 10, completion_tokens: 5, total_tokens: 15 }
  });
  assert.deepEqual(normalized, {
    choices: [{ message: { content: 'مرحبا' }, finish_reason: 'stop' }],
    usage: { prompt_tokens: 10, completion_tokens: 5 }
  });
  assert.throws(() => normalizeChatResponse({ choices: [] }), /Upstream error/);
  assert.throws(() => normalizeChatResponse(null), /Upstream error/);
});

const secrets = { alice: 'alice-test-token' };
const authenticate = createAccess(
  JSON.stringify([{ id: 'alice', hash: digest(secrets.alice), plan: 'free' }]), null
);

async function client(t, options = {}) {
  const server = createGateway({ authenticate, takeQuota: async () => 0, ...options })
    .listen(0, '127.0.0.1');
  t.after(() => new Promise(resolve => server.close(resolve)));
  await once(server, 'listening');
  return async function request(method, path, body) {
    const response = await fetch(`http://127.0.0.1:${server.address().port}${path}`, {
      method,
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${secrets.alice}` },
      body: body === undefined ? undefined : JSON.stringify(body)
    });
    return { status: response.status, body: await response.json(), retryAfter: response.headers.get('retry-after') };
  };
}

test('invalid chat body returns 400 without consuming quota', async t => {
  let quotaCalls = 0;
  const request = await client(t, { takeQuota: async () => { quotaCalls++; return 0; } });
  assert.equal((await request('POST', '/v1/chat/completions', { messages: [] })).status, 400);
  assert.equal((await request('POST', '/v1/chat/completions', { messages: [{ role: 'root', content: 'x' }] })).status, 400);
  assert.equal(quotaCalls, 0);
});

test('read endpoints are rate limited per account', async t => {
  const usage = { recent: async () => [] };
  const request = await client(t, { usage });
  let last;
  for (let i = 0; i < 121; i++) last = await request('GET', '/v1/usage');
  assert.equal(last.status, 429);
  assert.ok(Number(last.retryAfter) > 0);
});

test('story progress reports indexed chapters for resumable upload', async t => {
  const bookId = '7da74cd1-ead8-4a35-85b9-72c1b749d6b3';
  const story = {
    progress: async (account, book) => {
      assert.equal(account, 'user:alice');
      assert.equal(book, bookId);
      return { chapters: [{ chapter: 1, chunks: 3 }, { chapter: 2, chunks: 2 }], totalChunks: 5 };
    }
  };
  const request = await client(t, { story, storyModule: { splitChapter } });
  const result = await request('GET', `/v1/story/${bookId}/progress`);
  assert.equal(result.status, 200);
  assert.equal(result.body.totalChunks, 5);
  assert.deepEqual(result.body.chapters.map(c => c.chapter), [1, 2]);
});

test('story progress query aggregates per chapter with account isolation', async () => {
  const queries = [];
  const pool = {
    async query(sql, args) {
      queries.push({ sql, args });
      return { rows: [{ chapter: 1, chunks: 3 }, { chapter: 3, chunks: 1 }] };
    }
  };
  const story = createStory('unused', 'k', { pool });
  const progress = await story.progress('user:alice', 'book-1');
  assert.deepEqual(progress, {
    chapters: [{ chapter: 1, chunks: 3 }, { chapter: 3, chunks: 1 }],
    totalChunks: 4
  });
  assert.deepEqual(queries[0].args, ['user:alice', 'book-1']);
  assert.match(queries[0].sql, /GROUP BY chapter/);
});
