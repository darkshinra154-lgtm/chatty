import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { pool } from './pool.js';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const seedsDir = path.resolve(__dirname, '../../seeds');

async function runSeeds() {
  const files = (await fs.readdir(seedsDir))
    .filter((f) => f.endsWith('.sql'))
    .sort();

  for (const file of files) {
    const sql = await fs.readFile(path.join(seedsDir, file), 'utf8');
    console.log(`[seed] executing ${file}...`);
    await pool.query(sql);
  }
  console.log('[seed] done.');
}

runSeeds()
  .then(() => pool.end())
  .catch((err) => {
    console.error('[seed] failed:', err);
    process.exit(1);
  });
