import { createApp } from '../src/app.js';
import { openDb, seed } from '../src/db.js';

export const SECRET = 'test-secret';

/** Levanta la app en un puerto libre con una base en memoria ya sembrada. */
export async function startApp({ now } = {}) {
  const db = openDb(':memory:');
  seed(db);
  const app = createApp({ db, jwtSecret: SECRET, now });
  const server = await new Promise((resolve) => {
    const s = app.listen(0, '127.0.0.1', () => resolve(s));
  });
  const base = `http://127.0.0.1:${server.address().port}`;
  const close = () => new Promise((resolve) => server.close(resolve));
  return { db, base, close };
}

export async function login(base, username = 'test', password = 'test') {
  const res = await fetch(`${base}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password })
  });
  return { res, body: await res.json() };
}

export const authHeader = (token) => ({ Authorization: `Bearer ${token}` });
