import { DatabaseSync } from 'node:sqlite';
import fs from 'node:fs';
import path from 'node:path';

export function openDb(file = process.env.DB_PATH || 'data/tracker.db') {
  if (file !== ':memory:') fs.mkdirSync(path.dirname(file), { recursive: true });
  const db = new DatabaseSync(file);
  db.exec('PRAGMA foreign_keys = ON;');
  db.exec(`
    CREATE TABLE IF NOT EXISTS users (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      username TEXT NOT NULL UNIQUE,
      email TEXT NOT NULL UNIQUE,
      password_hash TEXT NOT NULL,
      role TEXT NOT NULL DEFAULT 'user' CHECK (role IN ('user', 'admin')),
      created_at INTEGER NOT NULL
    );
    CREATE TABLE IF NOT EXISTS games (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      external_id INTEGER UNIQUE,
      title TEXT NOT NULL,
      genre TEXT NOT NULL DEFAULT '',
      platform TEXT NOT NULL DEFAULT '',
      publisher TEXT NOT NULL DEFAULT '',
      developer TEXT NOT NULL DEFAULT '',
      release_date TEXT NOT NULL DEFAULT '',
      thumbnail TEXT NOT NULL DEFAULT '',
      description TEXT NOT NULL DEFAULT ''
    );
    CREATE INDEX IF NOT EXISTS idx_games_title ON games(title);
    CREATE TABLE IF NOT EXISTS entries (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
      game_id INTEGER NOT NULL REFERENCES games(id) ON DELETE CASCADE,
      status TEXT NOT NULL CHECK (status IN ('PLANNED', 'PLAYING', 'COMPLETED', 'DROPPED')),
      hours REAL NOT NULL DEFAULT 0 CHECK (hours >= 0),
      rating INTEGER CHECK (rating IS NULL OR rating BETWEEN 1 AND 10),
      review TEXT,
      score INTEGER NOT NULL DEFAULT 0,
      created_at INTEGER NOT NULL,
      updated_at INTEGER NOT NULL,
      UNIQUE (user_id, game_id)
    );
    CREATE INDEX IF NOT EXISTS idx_entries_game ON entries(game_id);
    CREATE TABLE IF NOT EXISTS votes (
      entry_id INTEGER NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
      user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
      value INTEGER NOT NULL CHECK (value IN (1, -1)),
      PRIMARY KEY (entry_id, user_id)
    );
  `);
  return db;
}
