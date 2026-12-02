import assert from 'node:assert/strict';
import test from 'node:test';
import { ReadableStream } from 'node:stream/web';
import { consumeEventStream, generateStream, streamDelta } from './provider.mjs';

function stream(parts) {
  return new ReadableStream({
    start(controller) {
      for (const part of parts) controller.enqueue(new TextEncoder().encode(part));
      controller.close();
    }
  });
}

test('parses split SSE events and ignores malformed payloads', async () => {
  let text = '';
  await consumeEventStream(stream([
    'data: {"choices":[{"delta":{"content":"مر"}}]}\n\n',
    'data: {"choices":[{"delta":{"content":"حبا"}}]}\n\nda',
    'ta: [DONE]\n\n'
  ]), delta => { text += delta; });
  assert.equal(text, 'مرحبا');
});

test('supports multi-line data and content arrays', () => {
  assert.deepEqual(streamDelta('{"choices":[{"delta":{"content":[{"text":"a"},{"text":"b"}]}}]}'), { done: false, text: 'ab' });
  assert.deepEqual(streamDelta('[DONE]'), { done: true, text: '' });
  assert.deepEqual(streamDelta('not-json'), { done: false, text: '' });
});

test('streaming usage frames are captured without being emitted as text', async () => {
  const frames = [];
  let text = '';
  await consumeEventStream(stream([
    'data: {"choices":[{"delta":{"content":"hello"}}]}\n\n',
    'data: {"choices":[],"usage":{"prompt_tokens":3,"completion_tokens":2}}\n\n',
    'data: [DONE]\n\n'
  ]), delta => { text += delta; }, frame => frames.push(frame));
  assert.equal(text, 'hello');
  assert.equal(frames.length, 1);
  assert.deepEqual(frames[0].usage, { prompt_tokens: 3, completion_tokens: 2 });
});

test('stream requests opt into final usage reporting', async () => {
  const originalFetch = global.fetch;
  try {
    let body;
    global.fetch = async (_url, options) => {
      body = JSON.parse(options.body);
      return {
        ok: true,
        body: new ReadableStream({
          start(controller) {
            controller.enqueue(new TextEncoder().encode('data: [DONE]\n\n'));
            controller.close();
          }
        })
      };
    };
    await generateStream([{ role: 'user', content: 'hi' }], () => {}, { OPENAI_API_KEY: 'k', OPENAI_MODEL: 'm' });
    assert.equal(body.stream, true);
    assert.deepEqual(body.stream_options, { include_usage: true });
  } finally {
    global.fetch = originalFetch;
  }
});
