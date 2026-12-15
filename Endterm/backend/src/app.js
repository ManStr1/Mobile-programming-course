import express from 'express';
import bcrypt from 'bcryptjs';
import { makeAuth } from './auth.js';
import { importFreeToGame } from './catalog.js';
import {
  HttpError, requireString, parseId, parseStatus, parseHours, parseRating,
  parseReview, parseVote, parseLimit, parseOffset,
} from './validate.js';

const wrap = (fn) => (req, res, next) => Promise.resolve(fn(req, res, next)).catch(next);
const now = () => Date.now();
const likePattern = (q) => `%${q.replace(/[\\%_]/g, (c) => `\\${c}`)}%`;
const round1 = (n) => (n === null || n === undefined ? null : Math.round(n * 10) / 10);

const ENTRY_SELECT = `
  SELECT e.*, g.title, g.genre, g.thumbnail
  FROM entries e JOIN games g ON g.id = e.game_id`;

export function createApp(db, { jwtSecret, fetchImpl = fetch } = {}) {
  const app = express();
  app.use(express.json({ limit: '100kb' }));

  const { signToken, optionalAuth, requireAuth, requireAdmin } = makeAuth(db, jwtSecret);

  const userDto = (u) => ({
    id: u.id, username: u.username, email: u.email, role: u.role, createdAt: u.created_at,
  });
  const gameDto = (g) => ({
    id: g.id, title: g.title, genre: g.genre, platform: g.platform, publisher: g.publisher,
    developer: g.developer, releaseDate: g.release_date, thumbnail: g.thumbnail, description: g.description,
  });
  const entryDto = (e) => ({
    id: e.id, gameId: e.game_id, title: e.title, genre: e.genre, thumbnail: e.thumbnail,
    status: e.status, hours: e.hours, rating: e.rating, review: e.review, score: e.score,
    createdAt: e.created_at, updatedAt: e.updated_at,
  });
  const reviewDto = (r) => ({
    id: r.id, gameId: r.game_id, author: r.username, status: r.status, hours: r.hours,
    rating: r.rating, review: r.review, score: r.score, myVote: r.my_vote ?? 0, updatedAt: r.updated_at,
  });

  const findGame = (id) => db.prepare('SELECT * FROM games WHERE id = ?').get(id);
  const gameStats = (gameId) => {
    const s = db.prepare(`
      SELECT COUNT(*) AS players,
             AVG(CASE WHEN hours > 0 THEN hours END) AS avg_hours,
             AVG(rating) AS avg_rating,
             SUM(CASE WHEN review IS NOT NULL AND TRIM(review) <> '' THEN 1 ELSE 0 END) AS reviews
      FROM entries WHERE game_id = ?`).get(gameId);
    return {
      players: s.players,
      avgHours: round1(s.avg_hours),
      avgRating: round1(s.avg_rating),
      reviews: s.reviews ?? 0,
    };
  };

  app.post('/api/auth/register', wrap(async (req, res) => {
    const body = req.body ?? {};
    const username = requireString(body.username, 'Логин', { min: 3, max: 20 });
    if (!/^[A-Za-z0-9_]+$/.test(username)) {
      throw new HttpError(400, 'Логин: только латиница, цифры и _');
    }
    const email = requireString(body.email, 'Email', { min: 5, max: 120 }).toLowerCase();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) throw new HttpError(400, 'Некорректный email');
    if (typeof body.password !== 'string' || body.password.length < 8 || body.password.length > 100) {
      throw new HttpError(400, 'Пароль: от 8 до 100 символов');
    }
    if (db.prepare('SELECT 1 FROM users WHERE username = ? OR email = ?').get(username, email)) {
      throw new HttpError(409, 'Логин или email уже заняты');
    }
    const hash = await bcrypt.hash(body.password, 10);
    const info = db.prepare(
      'INSERT INTO users (username, email, password_hash, role, created_at) VALUES (?, ?, ?, ?, ?)'
    ).run(username, email, hash, 'user', now());
    const user = db.prepare('SELECT * FROM users WHERE id = ?').get(info.lastInsertRowid);
    res.status(201).json({ token: signToken(user), user: userDto(user) });
  }));

  app.post('/api/auth/login', wrap(async (req, res) => {
    const body = req.body ?? {};
    const username = typeof body.username === 'string' ? body.username.trim() : '';
    const user = db.prepare('SELECT * FROM users WHERE username = ?').get(username);
    const ok = user && typeof body.password === 'string' && await bcrypt.compare(body.password, user.password_hash);
    if (!ok) throw new HttpError(401, 'Неверный логин или пароль');
    res.json({ token: signToken(user), user: userDto(user) });
  }));

  app.get('/api/auth/me', requireAuth, (req, res) => {
    const s = db.prepare(`
      SELECT COUNT(*) AS entries,
             SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed,
             COALESCE(SUM(hours), 0) AS total_hours
      FROM entries WHERE user_id = ?`).get(req.user.id);
    res.json({
      user: userDto(req.user),
      stats: { entries: s.entries, completed: s.completed ?? 0, totalHours: round1(s.total_hours) },
    });
  });

  app.get('/api/games', (req, res) => {
    const q = typeof req.query.q === 'string' ? req.query.q.trim() : '';
    const limit = parseLimit(req.query.limit);
    const offset = parseOffset(req.query.offset);
    const where = `WHERE title LIKE ? ESCAPE '\\'`;
    const pattern = likePattern(q);
    const total = db.prepare(`SELECT COUNT(*) AS n FROM games ${where}`).get(pattern).n;
    const rows = db.prepare(
      `SELECT id, title, genre, platform, thumbnail FROM games ${where} ORDER BY title LIMIT ? OFFSET ?`
    ).all(pattern, limit, offset);
    res.json({
      total,
      items: rows.map((g) => ({ id: g.id, title: g.title, genre: g.genre, platform: g.platform, thumbnail: g.thumbnail })),
    });
  });

  app.get('/api/games/:id', optionalAuth, (req, res) => {
    const id = parseId(req.params.id, 'id');
    const game = findGame(id);
    if (!game) throw new HttpError(404, 'Игра не найдена в каталоге');
    const my = req.user
      ? db.prepare('SELECT * FROM entries WHERE user_id = ? AND game_id = ?').get(req.user.id, id)
      : null;
    res.json({ game: gameDto(game), stats: gameStats(id), myEntry: my ? entryDto({ ...my, title: game.title, genre: game.genre, thumbnail: game.thumbnail }) : null });
  });

  app.get('/api/games/:id/reviews', optionalAuth, (req, res) => {
    const gameId = parseId(req.params.id, 'id');
    if (!findGame(gameId)) throw new HttpError(404, 'Игра не найдена в каталоге');
    const order = req.query.sort === 'new' ? 'e.updated_at DESC' : 'e.score DESC, e.updated_at DESC';
    const limit = parseLimit(req.query.limit);
    const offset = parseOffset(req.query.offset);
    const voterId = req.user?.id ?? 0;
    const base = `
      FROM entries e
      JOIN users u ON u.id = e.user_id
      LEFT JOIN votes v ON v.entry_id = e.id AND v.user_id = ?
      WHERE e.game_id = ? AND e.review IS NOT NULL AND TRIM(e.review) <> ''`;
    const total = db.prepare(`SELECT COUNT(*) AS n ${base}`).get(voterId, gameId).n;
    const rows = db.prepare(`
      SELECT e.id, e.game_id, u.username, e.status, e.hours, e.rating, e.review, e.score, e.updated_at, v.value AS my_vote
      ${base} ORDER BY ${order} LIMIT ? OFFSET ?`).all(voterId, gameId, limit, offset);
    res.json({ total, items: rows.map(reviewDto) });
  });

  app.get('/api/me/entries', requireAuth, (req, res) => {
    const rows = db.prepare(`${ENTRY_SELECT} WHERE e.user_id = ? ORDER BY e.updated_at DESC`).all(req.user.id);
    const filtered = typeof req.query.status === 'string' ? rows.filter((r) => r.status === req.query.status) : rows;
    res.json({ items: filtered.map(entryDto) });
  });

  app.post('/api/me/entries', requireAuth, (req, res) => {
    const body = req.body ?? {};
    const gameId = parseId(body.gameId, 'gameId');
    const status = parseStatus(body.status);
    const hours = parseHours(body.hours ?? 0);
    const rating = parseRating(body.rating ?? null);
    const review = parseReview(body.review ?? null);
    if (!findGame(gameId)) throw new HttpError(404, 'Игры нет в каталоге');
    if (db.prepare('SELECT 1 FROM entries WHERE user_id = ? AND game_id = ?').get(req.user.id, gameId)) {
      throw new HttpError(409, 'Эта игра уже есть в вашем трекере');
    }
    const t = now();
    const info = db.prepare(`
      INSERT INTO entries (user_id, game_id, status, hours, rating, review, score, created_at, updated_at)
      VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?)`).run(req.user.id, gameId, status, hours, rating, review, t, t);
    const row = db.prepare(`${ENTRY_SELECT} WHERE e.id = ?`).get(info.lastInsertRowid);
    res.status(201).json(entryDto(row));
  });

  app.patch('/api/me/entries/:id', requireAuth, (req, res) => {
    const id = parseId(req.params.id, 'id');
    const current = db.prepare('SELECT * FROM entries WHERE id = ? AND user_id = ?').get(id, req.user.id);
    if (!current) throw new HttpError(404, 'Запись не найдена');
    const b = req.body ?? {};
    const next = {
      status: 'status' in b ? parseStatus(b.status) : current.status,
      hours: 'hours' in b ? parseHours(b.hours) : current.hours,
      rating: 'rating' in b ? parseRating(b.rating) : current.rating,
      review: 'review' in b ? parseReview(b.review) : current.review,
    };
    db.prepare('UPDATE entries SET status = ?, hours = ?, rating = ?, review = ?, updated_at = ? WHERE id = ?')
      .run(next.status, next.hours, next.rating, next.review, now(), id);
    res.json(entryDto(db.prepare(`${ENTRY_SELECT} WHERE e.id = ?`).get(id)));
  });

  app.delete('/api/me/entries/:id', requireAuth, (req, res) => {
    const id = parseId(req.params.id, 'id');
    const info = db.prepare('DELETE FROM entries WHERE id = ? AND user_id = ?').run(id, req.user.id);
    if (info.changes === 0) throw new HttpError(404, 'Запись не найдена');
    res.status(204).end();
  });

  app.put('/api/reviews/:entryId/vote', requireAuth, (req, res) => {
    const entryId = parseId(req.params.entryId, 'entryId');
    const value = parseVote(req.body?.value);
    const entry = db.prepare('SELECT id, user_id, review FROM entries WHERE id = ?').get(entryId);
    if (!entry || !entry.review?.trim()) throw new HttpError(404, 'Отзыв не найден');
    if (entry.user_id === req.user.id) throw new HttpError(403, 'Нельзя голосовать за свой отзыв');

    db.exec('BEGIN');
    try {
      if (value === 0) {
        db.prepare('DELETE FROM votes WHERE entry_id = ? AND user_id = ?').run(entryId, req.user.id);
      } else {
        db.prepare(`
          INSERT INTO votes (entry_id, user_id, value) VALUES (?, ?, ?)
          ON CONFLICT(entry_id, user_id) DO UPDATE SET value = excluded.value`).run(entryId, req.user.id, value);
      }
      db.prepare(`
        UPDATE entries SET score = (SELECT COALESCE(SUM(value), 0) FROM votes WHERE entry_id = ?)
        WHERE id = ?`).run(entryId, entryId);
      db.exec('COMMIT');
    } catch (e) {
      db.exec('ROLLBACK');
      throw e;
    }
    const { score } = db.prepare('SELECT score FROM entries WHERE id = ?').get(entryId);
    res.json({ score, myVote: value });
  });

  app.post('/api/admin/catalog/import', requireAuth, requireAdmin, wrap(async (req, res) => {
    res.json(await importFreeToGame(db, fetchImpl));
  }));

  app.patch('/api/admin/games/:id', requireAuth, requireAdmin, (req, res) => {
    const id = parseId(req.params.id, 'id');
    const game = findGame(id);
    if (!game) throw new HttpError(404, 'Игра не найдена в каталоге');
    const b = req.body ?? {};
    const next = {
      title: 'title' in b ? requireString(b.title, 'Название', { min: 1, max: 200 }) : game.title,
      genre: 'genre' in b ? requireString(b.genre, 'Жанр', { min: 0, max: 100 }) : game.genre,
      description: 'description' in b ? requireString(b.description, 'Описание', { min: 0, max: 2000 }) : game.description,
    };
    db.prepare('UPDATE games SET title = ?, genre = ?, description = ? WHERE id = ?')
      .run(next.title, next.genre, next.description, id);
    res.json(gameDto(findGame(id)));
  });

  app.delete('/api/admin/games/:id', requireAuth, requireAdmin, (req, res) => {
    const id = parseId(req.params.id, 'id');
    const info = db.prepare('DELETE FROM games WHERE id = ?').run(id);
    if (info.changes === 0) throw new HttpError(404, 'Игра не найдена в каталоге');
    res.status(204).end();
  });

  app.use((req, res) => res.status(404).json({ error: 'Маршрут не найден' }));

  app.use((err, req, res, next) => {
    if (err instanceof HttpError) return res.status(err.status).json({ error: err.message });
    if (err.type === 'entity.parse.failed') return res.status(400).json({ error: 'Некорректный JSON' });
    if (String(err.message).includes('UNIQUE')) return res.status(409).json({ error: 'Конфликт данных' });
    console.error(err);
    res.status(500).json({ error: 'Внутренняя ошибка сервера' });
  });

  return app;
}
