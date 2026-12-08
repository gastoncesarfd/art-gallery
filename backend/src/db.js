import { DatabaseSync } from 'node:sqlite';
import { readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { artworks } from './data/artworks.js';
import { hashPassword } from './auth.js';

const here = dirname(fileURLToPath(import.meta.url));
const SCHEMA_PATH = join(here, '..', 'db', 'schema.sql');

/** Abre (o crea) la base. `file` puede ser ':memory:' para tests. */
export function openDb(file = ':memory:') {
  const db = new DatabaseSync(file);
  db.exec('PRAGMA foreign_keys = ON;');
  db.exec(readFileSync(SCHEMA_PATH, 'utf8'));
  return db;
}

/** Carga usuario de prueba y las 50 obras si las tablas están vacías. */
export function seed(db) {
  const userCount = db.prepare('SELECT COUNT(*) AS n FROM users').get().n;
  if (userCount === 0) {
    db.prepare('INSERT INTO users (username, password_hash) VALUES (?, ?)')
      .run('test', hashPassword('test'));
  }
  const artCount = db.prepare('SELECT COUNT(*) AS n FROM artworks').get().n;
  if (artCount === 0) {
    const insert = db.prepare(
      `INSERT INTO artworks (title, author, year, technique, dimensions, museum, description, image_file)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`
    );
    db.exec('BEGIN');
    try {
      for (const a of artworks) {
        insert.run(a.title, a.author, a.year, a.technique, a.dimensions, a.museum, a.description, a.imageFile);
      }
      db.exec('COMMIT');
    } catch (e) {
      db.exec('ROLLBACK');
      throw e;
    }
  }
}
