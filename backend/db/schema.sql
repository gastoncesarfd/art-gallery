-- Esquema relacional (SQLite). Se aplica al iniciar la app (idempotente).
CREATE TABLE IF NOT EXISTS users (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  username      TEXT    NOT NULL UNIQUE,
  password_hash TEXT    NOT NULL,          -- scrypt: "salt:hash" en hex
  created_at    TEXT    NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS artworks (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  title       TEXT NOT NULL,
  author      TEXT NOT NULL,
  year        TEXT NOT NULL,               -- texto: hay fechas aproximadas ("c. 1485")
  technique   TEXT NOT NULL,
  dimensions  TEXT NOT NULL,               -- alto × ancho en cm
  museum      TEXT NOT NULL,
  description TEXT NOT NULL CHECK (length(description) BETWEEN 100 AND 200),
  image_file  TEXT NOT NULL                -- nombre del archivo en Wikimedia Commons
);

CREATE INDEX IF NOT EXISTS idx_artworks_author ON artworks(author);
