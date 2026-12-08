import { test } from 'node:test';
import assert from 'node:assert/strict';
import { hashPassword, verifyPassword, signToken, verifyToken } from '../src/auth.js';

test('hashPassword genera hashes distintos (salt) y verifyPassword valida', () => {
  const a = hashPassword('secreto');
  const b = hashPassword('secreto');
  assert.notEqual(a, b);
  assert.equal(verifyPassword('secreto', a), true);
  assert.equal(verifyPassword('otra', a), false);
});

test('verifyPassword rechaza formatos de hash inválidos', () => {
  assert.equal(verifyPassword('x', ''), false);
  assert.equal(verifyPassword('x', 'sin-separador'), false);
});

test('signToken/verifyToken: ida y vuelta', () => {
  const t = signToken({ sub: 1 }, 's', 60, 1_000_000);
  const p = verifyToken(t, 's', 1_000_000);
  assert.equal(p.sub, 1);
  assert.equal(p.exp, 1000 + 60);
});

test('verifyToken rechaza token vencido', () => {
  const t = signToken({ sub: 1 }, 's', 60, 0);
  assert.equal(verifyToken(t, 's', 61_000), null);
});

test('verifyToken rechaza firma incorrecta, secreto distinto y basura', () => {
  const t = signToken({ sub: 1 }, 's', 60);
  const [h, b] = t.split('.');
  assert.equal(verifyToken(`${h}.${b}.firmafalsa`, 's'), null);
  assert.equal(verifyToken(t, 'otro-secreto'), null);
  assert.equal(verifyToken('no.es.jwt', 's'), null);
  assert.equal(verifyToken('abc', 's'), null);
  assert.equal(verifyToken(undefined, 's'), null);
});

test('verifyToken rechaza payload que no es JSON válido aunque la firma coincida', async () => {
  const { createHmac } = await import('node:crypto');
  const h = Buffer.from('{}').toString('base64url');
  const b = Buffer.from('esto no es json').toString('base64url');
  const sig = createHmac('sha256', 's').update(`${h}.${b}`).digest('base64url');
  assert.equal(verifyToken(`${h}.${b}.${sig}`, 's'), null);
});
