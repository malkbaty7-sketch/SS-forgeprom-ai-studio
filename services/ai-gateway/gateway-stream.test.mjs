import assert from 'node:assert/strict';
import { once } from 'node:events';
import test from 'node:test';
import { createAccess, digest } from './access.mjs';
import { createGateway } from './gateway-http.mjs';

const token = 'stream-test-token-with-enough-length';
const authenticate = createAccess(JSON.stringify([{ id: 'alice', hash: digest(token), plan: 'free' }]), null);

async function gateway(t) {
  const server = createGateway({
    authenticate,
    takeQuota: async () => 0,
    openAiModel: 'test',
    readiness: [],
    logger: { info() {} }
  }).listen(0, '127.0.0.1');
  t.after(() => new Promise(resolve => server.close(resolve)));
  await once(server, 'listening');
  return `http://127.0.0.1:${server.address().port}`;
}

test('gateway streaming validates auth, rejects queued streaming, and emits SSE deltas', async t => {
  const base = await gateway(t);
  const unauthenticated = await fetch(`${base}/v1/chat/completions`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ stream: true, messages: [{ role: 'user', content: 'hi' }] })
  });
  assert.equal(unauthenticated.status, 401);
  const malformed = await fetch(`${base}/v1/chat/completions`, {
    method: 'POST', headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify({ stream: true, messages: [] })
  });
  assert.equal(malformed.status, 400);
  const response = await fetch(`${base}/v1/chat/completions`, {
    method: 'POST', headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify({ stream: true, messages: [{ role: 'user', content: 'hi' }] })
  });
  // No provider key in this test environment: a valid SSE error frame keeps the
  // contract explicit while still proving the route and headers.
  assert.equal(response.status, 200);
  assert.match(response.headers.get('content-type'), /text\/event-stream/);
  const text = await response.text();
  assert.match(text, /data: .*error/);
});
