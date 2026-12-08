import express from 'express';
import { signToken, verifyToken, verifyPassword } from './auth.js';

const IMAGE_BASE = 'https://commons.wikimedia.org/wiki/Special:FilePath/';
const TOKEN_TTL_SEC = 60 * 60; // 1 hora
const DEFAULT_PAGE_SIZE = 10;
const MAX_PAGE_SIZE = 50;

export const imageUrl = (file, width) =>
  `${IMAGE_BASE}${encodeURIComponent(file)}?width=${width}`;

const toListItem = (r) => ({
  id: r.id,
  title: r.title,
  author: r.author,
  year: r.year,
  technique: r.technique,
  dimensions: r.dimensions,
  imageUrl: imageUrl(r.image_file, 800)
});

const toDetail = (r) => ({
  id: r.id,
  title: r.title,
  author: r.author,
  year: r.year,
  technique: r.technique,
  dimensions: r.dimensions,
  museum: r.museum,
  description: r.description,
  imageUrl: imageUrl(r.image_file, 1280)
});

const error = (res, status, code, message) =>
  res.status(status).json({ error: { code, message } });

/** Parsea un entero positivo; devuelve null si es inválido. */
function positiveInt(value, fallback) {
  if (value === undefined) return fallback;
  if (!/^\d+$/.test(String(value))) return null;
  const n = Number(value);
  return n >= 1 ? n : null;
}

export function createApp({ db, jwtSecret, now = () => Date.now() }) {
  const app = express();
  app.use(express.json());

  app.get('/health', (_req, res) => res.json({ status: 'ok' }));

  // ---------- Login ----------
  app.post('/api/v1/auth/login', (req, res) => {
    const { username, password } = req.body ?? {};
    if (typeof username !== 'string' || typeof password !== 'string' || !username || !password) {
      return error(res, 400, 'INVALID_REQUEST', 'Se requieren "username" y "password".');
    }
    const user = db.prepare('SELECT id, username, password_hash FROM users WHERE username = ?').get(username);
    if (!user || !verifyPassword(password, user.password_hash)) {
      return error(res, 401, 'INVALID_CREDENTIALS', 'Usuario o contraseña incorrectos.');
    }
    const token = signToken({ sub: user.id, username: user.username }, jwtSecret, TOKEN_TTL_SEC, now());
    res.json({ token, tokenType: 'Bearer', expiresIn: TOKEN_TTL_SEC, user: { id: user.id, username: user.username } });
  });

  // ---------- Middleware de autenticación ----------
  const requireAuth = (req, res, next) => {
    const header = req.get('Authorization') ?? '';
    const match = header.match(/^Bearer (.+)$/);
    const payload = match ? verifyToken(match[1], jwtSecret, now()) : null;
    if (!payload) return error(res, 401, 'UNAUTHORIZED', 'Token ausente, inválido o vencido.');
    req.user = payload;
    next();
  };

  // ---------- Listado paginado ----------
  app.get('/api/v1/artworks', requireAuth, (req, res) => {
    const page = positiveInt(req.query.page, 1);
    const pageSize = positiveInt(req.query.pageSize, DEFAULT_PAGE_SIZE);
    if (page === null || pageSize === null || pageSize > MAX_PAGE_SIZE) {
      return error(res, 400, 'INVALID_PAGINATION',
        `"page" debe ser >= 1 y "pageSize" entre 1 y ${MAX_PAGE_SIZE}.`);
    }
    const totalItems = db.prepare('SELECT COUNT(*) AS n FROM artworks').get().n;
    const totalPages = Math.ceil(totalItems / pageSize);
    const rows = db.prepare(
      `SELECT id, title, author, year, technique, dimensions, image_file
         FROM artworks ORDER BY id LIMIT ? OFFSET ?`
    ).all(pageSize, (page - 1) * pageSize);
    res.json({
      page, pageSize, totalItems, totalPages,
      hasNext: page < totalPages,
      items: rows.map(toListItem)
    });
  });

  // ---------- Detalle ----------
  app.get('/api/v1/artworks/:id', requireAuth, (req, res) => {
    if (!/^\d+$/.test(req.params.id)) {
      return error(res, 400, 'INVALID_ID', '"id" debe ser un entero positivo.');
    }
    const row = db.prepare('SELECT * FROM artworks WHERE id = ?').get(Number(req.params.id));
    if (!row) return error(res, 404, 'NOT_FOUND', 'La obra no existe.');
    res.json(toDetail(row));
  });

  app.use((_req, res) => error(res, 404, 'NOT_FOUND', 'Ruta inexistente.'));
  // eslint-disable-next-line no-unused-vars
  app.use((err, _req, res, _next) => {
    if (err.type === 'entity.parse.failed') return error(res, 400, 'INVALID_JSON', 'JSON mal formado.');
    console.error(err);
    error(res, 500, 'INTERNAL_ERROR', 'Error interno.');
  });
  return app;
}
