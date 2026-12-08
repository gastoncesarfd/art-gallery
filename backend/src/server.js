import { randomBytes } from 'node:crypto';
import { createApp } from './app.js';
import { openDb, seed } from './db.js';

const PORT = Number(process.env.PORT ?? 3000);
const DB_FILE = process.env.DB_FILE ?? 'db/gallery.sqlite';
const jwtSecret = process.env.JWT_SECRET ?? randomBytes(32).toString('hex');
if (!process.env.JWT_SECRET) {
  console.warn('JWT_SECRET no definido: se usa uno aleatorio (los tokens se invalidan al reiniciar).');
}

const db = openDb(DB_FILE);
seed(db);
createApp({ db, jwtSecret }).listen(PORT, () => {
  console.log(`API escuchando en http://localhost:${PORT}  (DB: ${DB_FILE})`);
});
// Test de CI
