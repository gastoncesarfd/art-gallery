import { openDb, seed } from './db.js';

const file = process.env.DB_FILE ?? 'db/gallery.sqlite';
const db = openDb(file);
seed(db);
const n = db.prepare('SELECT COUNT(*) AS n FROM artworks').get().n;
console.log(`Base lista en ${file}: ${n} obras.`);
