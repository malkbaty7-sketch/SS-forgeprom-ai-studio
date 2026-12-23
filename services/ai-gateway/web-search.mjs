import { readBoundedJson } from './provider.mjs';

export const QUERY_LIMIT = 300;
const RESULT_LIMIT = 8;

export function webQuery(body) {
  if (typeof body?.query !== 'string') return null;
  const query = body.query.trim();
  return query && query.length <= QUERY_LIMIT && !/[\u0000-\u001f\u007f]/u.test(query) ? query : null;
}

// v2.2 — تنقية نتيجة بحث: إزالة وسوم/كيانات HTML من العنوان والمقتطف،
// وحذف معلمات التتبع والجزء (#) من الرابط قبل العرض وإزالة التكرار،
// حتى لا تصل روابط تتبع للمستخدم ولا تتكرر النتيجة نفسها بمعلمات مختلفة.
const TRACKING = /^(utm_|fbclid$|gclid$|mc_cid$|mc_eid$|ref$|source$)/i;

export function cleanSearchText(value, limit) {
  if (typeof value !== 'string') return '';
  return value
    .replace(/<[^>]*>/g, ' ')
    .replace(/&amp;/g, '&').replace(/&lt;/g, '<').replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"').replace(/&#39;|&apos;/g, "'").replace(/&nbsp;/g, ' ')
    .replace(/[\u0000-\u001f\u007f]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
    .slice(0, limit);
}

export function canonicalSearchUrl(raw) {
  let url;
  try { url = new URL(raw); } catch { return null; }
  if (url.protocol !== 'https:' || url.username || url.password) return null;
  url.hash = '';
  for (const name of [...url.searchParams.keys()]) {
    if (TRACKING.test(name)) url.searchParams.delete(name);
  }
  return url.href;
}

export function createWebSearch(key, fetcher = fetch) {
  if (!key?.trim()) throw new Error('Configure BRAVE_SEARCH_API_KEY');
  return async function search(query) {
    const endpoint = new URL('https://api.search.brave.com/res/v1/web/search');
    endpoint.search = new URLSearchParams({ q: query, count: RESULT_LIMIT, safesearch: 'moderate', text_decorations: 'false' });
    const response = await fetcher(endpoint, {
      headers: { Accept: 'application/json', 'X-Subscription-Token': key },
      signal: AbortSignal.timeout(8000), redirect: 'error',
    });
    if (!response.ok) throw new Error('Search provider unavailable');
    const { web } = await readBoundedJson(response, 1024 * 1024);
    const results = [];
    const seen = new Set();
    for (const entry of Array.isArray(web?.results) ? web.results : []) {
      if (typeof entry?.url !== 'string' || entry.url.length > 2048 || typeof entry.title !== 'string') continue;
      const href = canonicalSearchUrl(entry.url);
      const title = cleanSearchText(entry.title, 250);
      if (!title || !href || seen.has(href)) continue;
      seen.add(href);
      results.push({ url: href, title, snippet: cleanSearchText(entry.description, 600) });
      if (results.length === RESULT_LIMIT) break;
    }
    return results;
  };
}
