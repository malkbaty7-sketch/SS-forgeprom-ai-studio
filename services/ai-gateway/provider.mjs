const MAX_LINE = 1024 * 1024;
const MAX_STREAM_TEXT = 2_000_000;
export const MAX_PROVIDER_JSON_BYTES = 2 * 1024 * 1024;

/**
 * قراءة JSON من مزوّد بسقف بايتات صارم: رد ضخم أو بطيء لا يستهلك ذاكرة
 * البوابة بلا حد. يُلغى الجسم فور تجاوز السقف.
 */
export async function readBoundedJson(response, maxBytes = MAX_PROVIDER_JSON_BYTES) {
  const body = response?.body;
  if (!body?.getReader) {
    // بدائل اختبار محلية فقط؛ fetch الحقيقي يعطي جسمًا قابلًا للقراءة دائمًا.
    if (typeof response?.json === 'function') return response.json();
    throw new Error('Upstream response has no body');
  }
  const reader = body.getReader();
  const chunks = [];
  let total = 0;
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    total += value.byteLength;
    if (total > maxBytes) {
      await reader.cancel().catch(() => {});
      throw new Error('Upstream response too large');
    }
    chunks.push(value);
  }
  const merged = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) { merged.set(chunk, offset); offset += chunk.byteLength; }
  return JSON.parse(new TextDecoder().decode(merged));
}

/**
 * رد مصغّر ثابت المخطط بدل تمرير رد المزوّد كاملًا: لا حقول داخلية ولا
 * بصمات نظام ولا محتوى زائد يصل العميل. الاستهلاك يُمرَّر فقط إن كان
 * عدّادين صحيحين آمنين.
 */
export function normalizeChatResponse(data) {
  const choice = Array.isArray(data?.choices) ? data.choices[0] : null;
  const content = choice?.message?.content;
  if (typeof content !== 'string' || !content) throw new Error('Upstream error');
  const normalized = { choices: [{ message: { content } }] };
  if (typeof choice.finish_reason === 'string') {
    normalized.choices[0].finish_reason = choice.finish_reason.slice(0, 64);
  }
  const usage = data?.usage;
  if (Number.isSafeInteger(usage?.prompt_tokens) && usage.prompt_tokens >= 0 &&
      Number.isSafeInteger(usage?.completion_tokens) && usage.completion_tokens >= 0) {
    normalized.usage = {
      prompt_tokens: usage.prompt_tokens,
      completion_tokens: usage.completion_tokens
    };
  }
  return normalized;
}

function upstreamRequest(messages, { OPENAI_API_KEY, OPENAI_MODEL } = process.env, stream = false) {
  return fetch('https://api.openai.com/v1/chat/completions', {
    method: 'POST', redirect: 'error', signal: AbortSignal.timeout(45_000),
    headers: { Authorization: `Bearer ${OPENAI_API_KEY}`, 'Content-Type': 'application/json', Accept: stream ? 'text/event-stream' : 'application/json' },
    body: JSON.stringify({
      model: OPENAI_MODEL,
      messages: messages.map(({ role, content }) => ({ role, content })),
      max_completion_tokens: 4096,
      ...(stream ? { stream: true, stream_options: { include_usage: true } } : {})
    })
  });
}

export async function generate(messages, env = process.env) {
  const upstream = await upstreamRequest(messages, env, false);
  if (!upstream.ok) { await upstream.body?.cancel(); throw new Error('Upstream error'); }
  return normalizeChatResponse(await readBoundedJson(upstream));
}

/** Extract text deltas from an OpenAI-compatible SSE `data:` payload. */
export function streamDelta(data) {
  if (data.trim() === '[DONE]') return { done: true, text: '' };
  let parsed;
  try { parsed = JSON.parse(data); } catch { return { done: false, text: '' }; }
  const choice = Array.isArray(parsed?.choices) ? parsed.choices[0] : null;
  const content = choice?.delta?.content;
  if (typeof content === 'string') return { done: false, text: content };
  if (Array.isArray(content)) {
    return { done: false, text: content.map(part => typeof part?.text === 'string' ? part.text : '').join('') };
  }
  return { done: false, text: '' };
}

/**
 * Parse an SSE byte stream without buffering the whole response. The callback
 * receives provider text deltas; malformed/partial events are ignored safely.
 */
export async function consumeEventStream(body, onText, onUsage = () => {}) {
  const reader = body.getReader();
  const decoder = new TextDecoder();
  let buffered = '';
  let eventLines = [];
  let emittedChars = 0;
  async function flush() {
    const data = eventLines.join('\n');
    eventLines = [];
    if (!data.startsWith('data:')) return false;
    const payload = data.slice(5).trim();
    if (payload !== '[DONE]') {
      try {
        const parsed = JSON.parse(payload);
        if (parsed && typeof parsed === 'object' && parsed.usage) onUsage(parsed);
      } catch { /* malformed usage frames are ignored */ }
    }
    const delta = streamDelta(payload);
    if (delta.text) {
      emittedChars += delta.text.length;
      if (emittedChars > MAX_STREAM_TEXT) throw new Error('Upstream stream too large');
      await onText(delta.text);
    }
    return delta.done;
  }
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    buffered += decoder.decode(value, { stream: true });
    if (buffered.length > MAX_LINE) throw new Error('Upstream event too large');
    let newline;
    while ((newline = buffered.indexOf('\n')) >= 0) {
      const line = buffered.slice(0, newline).replace(/\r$/, '');
      buffered = buffered.slice(newline + 1);
      if (line === '') {
        if (await flush()) { await reader.cancel(); return; }
      } else eventLines.push(line);
    }
  }
  if (buffered) eventLines.push(buffered.replace(/\r$/, ''));
  await flush();
}

/** Stream a provider response as SSE-compatible deltas. */
export async function generateStream(messages, onText, env = process.env, onUsage = () => {}) {
  const upstream = await upstreamRequest(messages, env, true);
  if (!upstream.ok || !upstream.body) { await upstream.body?.cancel(); throw new Error('Upstream error'); }
  await consumeEventStream(upstream.body, onText, onUsage);
}
