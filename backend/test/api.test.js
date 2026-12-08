import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import { startApp, login, authHeader, SECRET } from './helpers.js';
import { signToken } from '../src/auth.js';
import { imageUrl } from '../src/app.js';

let ctx;
let token;
before(async () => {
  ctx = await startApp();
  token = (await login(ctx.base)).body.token;
});
after(() => ctx.close());

const get = (path, headers = authHeader(token)) => fetch(`${ctx.base}${path}`, { headers });

// ---------- /health ----------
test('GET /health responde ok sin autenticación', async () => {
  const res = await fetch(`${ctx.base}/health`);
  assert.equal(res.status, 200);
  assert.deepEqual(await res.json(), { status: 'ok' });
});

// ---------- login ----------
test('login correcto (test/test) devuelve token', async () => {
  const { res, body } = await login(ctx.base);
  assert.equal(res.status, 200);
  assert.equal(body.tokenType, 'Bearer');
  assert.ok(body.token.split('.').length === 3);
  assert.equal(body.user.username, 'test');
});

test('login con contraseña incorrecta devuelve 401', async () => {
  const { res, body } = await login(ctx.base, 'test', 'mala');
  assert.equal(res.status, 401);
  assert.equal(body.error.code, 'INVALID_CREDENTIALS');
});

test('login con usuario inexistente devuelve 401', async () => {
  const { res } = await login(ctx.base, 'nadie', 'test');
  assert.equal(res.status, 401);
});

test('login sin credenciales o con tipos inválidos devuelve 400', async () => {
  for (const payload of [{}, { username: 'test' }, { username: 1, password: 2 }, { username: '', password: '' }]) {
    const res = await fetch(`${ctx.base}/api/v1/auth/login`, {
      method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload)
    });
    assert.equal(res.status, 400);
  }
});

test('login sin body devuelve 400', async () => {
  const res = await fetch(`${ctx.base}/api/v1/auth/login`, { method: 'POST' });
  assert.equal(res.status, 400);
});

test('JSON mal formado devuelve 400 INVALID_JSON', async () => {
  const res = await fetch(`${ctx.base}/api/v1/auth/login`, {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: '{no-json'
  });
  assert.equal(res.status, 400);
  assert.equal((await res.json()).error.code, 'INVALID_JSON');
});

// ---------- autenticación ----------
test('endpoints protegidos sin token devuelven 401', async () => {
  for (const path of ['/api/v1/artworks', '/api/v1/artworks/1']) {
    const res = await get(path, {});
    assert.equal(res.status, 401);
    assert.equal((await res.json()).error.code, 'UNAUTHORIZED');
  }
});

test('token inválido o con esquema incorrecto devuelve 401', async () => {
  assert.equal((await get('/api/v1/artworks', { Authorization: 'Bearer basura' })).status, 401);
  assert.equal((await get('/api/v1/artworks', { Authorization: `Basic ${token}` })).status, 401);
});

test('token vencido devuelve 401', async () => {
  const expired = signToken({ sub: 1 }, SECRET, 1, Date.now() - 10_000);
  assert.equal((await get('/api/v1/artworks', authHeader(expired))).status, 401);
});

// ---------- listado ----------
test('listado: por defecto página 1 con 10 ítems y metadatos', async () => {
  const res = await get('/api/v1/artworks');
  const body = await res.json();
  assert.equal(res.status, 200);
  assert.equal(body.page, 1);
  assert.equal(body.pageSize, 10);
  assert.equal(body.totalItems, 50);
  assert.equal(body.totalPages, 5);
  assert.equal(body.hasNext, true);
  assert.equal(body.items.length, 10);
  assert.deepEqual(Object.keys(body.items[0]).sort(),
    ['author', 'dimensions', 'id', 'imageUrl', 'technique', 'title', 'year']);
});

test('listado: la última página no tiene siguiente', async () => {
  const body = await (await get('/api/v1/artworks?page=5&pageSize=10')).json();
  assert.equal(body.hasNext, false);
  assert.equal(body.items.length, 10);
});

test('listado: página fuera de rango devuelve lista vacía', async () => {
  const body = await (await get('/api/v1/artworks?page=99')).json();
  assert.deepEqual(body.items, []);
  assert.equal(body.hasNext, false);
});

test('listado: recorrer todas las páginas trae las 50 obras sin repetir', async () => {
  const ids = [];
  for (let p = 1; p <= 5; p++) {
    const body = await (await get(`/api/v1/artworks?page=${p}&pageSize=10`)).json();
    ids.push(...body.items.map((i) => i.id));
  }
  assert.equal(ids.length, 50);
  assert.equal(new Set(ids).size, 50);
});

test('listado: parámetros de paginación inválidos devuelven 400', async () => {
  for (const q of ['page=0', 'page=-1', 'page=abc', 'pageSize=0', 'pageSize=51', 'pageSize=x']) {
    const res = await get(`/api/v1/artworks?${q}`);
    assert.equal(res.status, 400, q);
    assert.equal((await res.json()).error.code, 'INVALID_PAGINATION');
  }
});

test('listado: la imagen apunta a Wikimedia Commons con el ancho esperado', async () => {
  const body = await (await get('/api/v1/artworks?pageSize=1')).json();
  assert.match(body.items[0].imageUrl,
    /^https:\/\/commons\.wikimedia\.org\/wiki\/Special:FilePath\/.+\?width=800$/);
});

// ---------- detalle ----------
test('detalle: devuelve la obra con descripción y museo', async () => {
  const res = await get('/api/v1/artworks/1');
  const body = await res.json();
  assert.equal(res.status, 200);
  assert.equal(body.id, 1);
  assert.equal(body.title, 'La Gioconda (Mona Lisa)');
  assert.ok(body.description.length >= 100 && body.description.length <= 200);
  assert.ok(body.museum);
  assert.match(body.imageUrl, /width=1280$/);
});

test('detalle: id inexistente devuelve 404', async () => {
  const res = await get('/api/v1/artworks/9999');
  assert.equal(res.status, 404);
  assert.equal((await res.json()).error.code, 'NOT_FOUND');
});

test('detalle: id no numérico devuelve 400', async () => {
  const res = await get('/api/v1/artworks/abc');
  assert.equal(res.status, 400);
});

test('ruta inexistente devuelve 404 JSON', async () => {
  const res = await get('/api/v1/nada');
  assert.equal(res.status, 404);
  assert.equal((await res.json()).error.code, 'NOT_FOUND');
});

test('imageUrl codifica caracteres especiales del nombre de archivo', () => {
  assert.equal(imageUrl('A b,ñ.jpg', 100),
    'https://commons.wikimedia.org/wiki/Special:FilePath/A%20b%2C%C3%B1.jpg?width=100');
});
