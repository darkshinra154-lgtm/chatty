import pg from 'pg';
import { env } from '../config/env.js';

const { Pool } = pg;

export const pool = new Pool({
  connectionString: env.databaseUrl || undefined,
  max: 20,
  idleTimeoutMillis: 30_000,
  connectionTimeoutMillis: 5_000,
});

export async function query(text, params = []) {
  return pool.query(text, params);
}

export async function withTransaction(fn) {
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const result = await fn(client);
    await client.query('COMMIT');
    return result;
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

export async function checkDatabaseHealth() {
  if (!env.databaseUrl) {
    return { status: 'unconfigured', message: 'DATABASE_URL not set' };
  }
  try {
    const res = await pool.query('SELECT NOW() AS now');
    return { status: 'ok', time: res.rows[0].now };
  } catch (err) {
    return { status: 'error', message: err.message };
  }
}
