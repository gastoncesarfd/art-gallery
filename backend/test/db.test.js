import { test } from 'node:test';
import assert from 'node:assert/strict';
import { openDb, seed } from '../src/db.js';
import { artworks } from '../src/data/artworks.js';

test('seed carga 50 obras y el usuario test', () => {
  const db = openDb(':memory:');
  seed(db);
  assert.equal(db.prepare('SELECT COUNT(*) AS n FROM artworks').get().n, 50);
  assert.equal(db.prepare('SELECT COUNT(*) AS n FROM users').get().n, 1);
});

test('seed es idempotente', () => {
  const db = openDb(':memory:');
  seed(db);
  seed(db);
  assert.equal(db.prepare('SELECT COUNT(*) AS n FROM artworks').get().n, 50);
  assert.equal(db.prepare('SELECT COUNT(*) AS n FROM users').get().n, 1);
});

test('todas las descripciones miden entre 100 y 200 caracteres', () => {
  for (const a of artworks) {
    assert.ok(a.description.length >= 100 && a.description.length <= 200,
      `${a.title}: ${a.description.length}`);
  }
});

test('títulos e imágenes son únicos', () => {
  assert.equal(new Set(artworks.map((a) => a.title)).size, artworks.length);
  assert.equal(new Set(artworks.map((a) => a.imageFile)).size, artworks.length);
});

test('el CHECK del esquema rechaza descripciones fuera de rango', () => {
  const db = openDb(':memory:');
  assert.throws(() =>
    db.prepare(`INSERT INTO artworks (title, author, year, technique, dimensions, museum, description, image_file)
                VALUES ('t','a','1','t','d','m','corta','f.jpg')`).run());
});

test('seed hace rollback si una obra falla', () => {
  const db = openDb(':memory:');
  // fuerza un fallo: tabla bloqueada por un trigger
  db.exec(`CREATE TRIGGER boom AFTER INSERT ON artworks WHEN NEW.id = 3 BEGIN SELECT RAISE(ABORT, 'boom'); END;`);
  assert.throws(() => seed(db), /boom/);
  assert.equal(db.prepare('SELECT COUNT(*) AS n FROM artworks').get().n, 0);
});
