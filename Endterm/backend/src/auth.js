import jwt from 'jsonwebtoken';
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { HttpError } from './validate.js';

export function loadJwtSecret() {
  if (process.env.JWT_SECRET) return process.env.JWT_SECRET;
  const file = path.join(process.env.DATA_DIR || 'data', 'jwt.secret');
  if (!fs.existsSync(file)) {
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, crypto.randomBytes(32).toString('hex'), { mode: 0o600 });
  }
  return fs.readFileSync(file, 'utf8').trim();
}

export function makeAuth(db, secret) {
  if (!secret) throw new Error('JWT secret is required');

  const signToken = (user) => jwt.sign({ sub: user.id }, secret, { expiresIn: '30d' });

  function resolveUser(req) {
    const header = req.headers.authorization || '';
    const match = /^Bearer (.+)$/.exec(header);
    if (!match) return null;
    let payload;
    try {
      payload = jwt.verify(match[1], secret);
    } catch {
      throw new HttpError(401, 'Сессия недействительна, войдите снова');
    }
    const user = db.prepare('SELECT * FROM users WHERE id = ?').get(payload.sub);
    if (!user) throw new HttpError(401, 'Сессия недействительна, войдите снова');
    return user;
  }

  const optionalAuth = (req, res, next) => {
    try {
      req.user = resolveUser(req) ?? null;
      next();
    } catch (e) {
      next(e);
    }
  };

  const requireAuth = (req, res, next) => {
    try {
      const user = resolveUser(req);
      if (!user) throw new HttpError(401, 'Требуется вход в аккаунт');
      req.user = user;
      next();
    } catch (e) {
      next(e);
    }
  };

  const requireAdmin = (req, res, next) => {
    if (req.user?.role !== 'admin') return next(new HttpError(403, 'Доступно только администратору'));
    next();
  };

  return { signToken, optionalAuth, requireAuth, requireAdmin };
}
