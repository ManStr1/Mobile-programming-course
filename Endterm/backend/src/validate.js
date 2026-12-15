export class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

export const STATUSES = ['PLANNED', 'PLAYING', 'COMPLETED', 'DROPPED'];

export function requireString(value, field, { min = 1, max = 255 } = {}) {
  if (typeof value !== 'string') throw new HttpError(400, `Поле «${field}» обязательно`);
  const v = value.trim();
  if (v.length < min) throw new HttpError(400, `«${field}»: минимум ${min} симв.`);
  if (v.length > max) throw new HttpError(400, `«${field}»: максимум ${max} симв.`);
  return v;
}

export function parseId(value, field) {
  const n = Number(value);
  if (!Number.isInteger(n) || n <= 0) throw new HttpError(400, `Некорректный ${field}`);
  return n;
}

export function parseStatus(value) {
  if (!STATUSES.includes(value)) throw new HttpError(400, `Статус: ${STATUSES.join(', ')}`);
  return value;
}

export function parseHours(value) {
  if (typeof value !== 'number' || !Number.isFinite(value) || value < 0 || value > 100000) {
    throw new HttpError(400, 'Часы: число от 0 до 100000');
  }
  return Math.round(value * 10) / 10;
}

export function parseRating(value) {
  if (value === null) return null;
  if (!Number.isInteger(value) || value < 1 || value > 10) {
    throw new HttpError(400, 'Оценка: целое число от 1 до 10');
  }
  return value;
}

export function parseReview(value) {
  if (value === null || value === undefined || value === '') return null;
  if (typeof value !== 'string' || value.length > 2000) {
    throw new HttpError(400, 'Обзор: текст до 2000 символов');
  }
  const t = value.trim();
  return t.length ? t : null;
}

export function parseVote(value) {
  if (![1, -1, 0].includes(value)) throw new HttpError(400, 'Голос: 1, -1 или 0 (0 — убрать голос)');
  return value;
}

export function parseLimit(value, def = 20, max = 50) {
  const n = Number(value ?? def);
  if (!Number.isInteger(n) || n < 1) return def;
  return Math.min(n, max);
}

export function parseOffset(value) {
  const n = Number(value ?? 0);
  return Number.isInteger(n) && n >= 0 ? n : 0;
}
