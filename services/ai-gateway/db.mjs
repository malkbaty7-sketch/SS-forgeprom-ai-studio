import { Pool } from 'pg';

/**
 * v2.0 — Pool PostgreSQL واحد لكل عملية بوابة/عامل بدل خمسة Pools منفصلة
 * (حصة/مهام/استهلاك/قصة/فوترة) كانت تفتح حتى 19 اتصالًا بلا داعٍ.
 * كل الوحدات تقبل { pool } محقونًا؛ وغيابه يبني Pool بالحدود نفسها.
 */

export function validateDatabaseUrl(raw) {
  if (typeof raw !== 'string' || !raw.trim()) {
    throw new Error('Configure DATABASE_URL');
  }
  // NUL في عنوان الاتصال قد يقتطع السلسلة عند طبقات C فيخفي جزءًا منها.
  if (raw.includes('\0')) throw new Error('DATABASE_URL must not contain NUL');
  let url;
  try { url = new URL(raw); } catch { throw new Error('DATABASE_URL is not a valid URL'); }
  if (url.protocol !== 'postgres:' && url.protocol !== 'postgresql:') {
    throw new Error('DATABASE_URL must use postgres:// or postgresql://');
  }
  return raw;
}

export function createPool(connectionString, { max = 8 } = {}) {
  const pool = new Pool({
    connectionString: validateDatabaseUrl(connectionString),
    max,
    connectionTimeoutMillis: 2000,
    query_timeout: 5000,
    statement_timeout: 5000,
    idleTimeoutMillis: 30_000
  });
  // خطأ اتصال خامل لا يجب أن يقتل العملية ولا يسرّب تفاصيل الاتصال.
  pool.on('error', () => console.error('Gateway database connection failed'));
  return pool;
}
