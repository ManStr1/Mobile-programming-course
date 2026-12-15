import { HttpError } from './validate.js';

const SOURCE = 'https://www.freetogame.com/api/games';
const text = (v) => (typeof v === 'string' ? v : '');

export async function importFreeToGame(db, fetchImpl = fetch) {
  let res;
  try {
    res = await fetchImpl(SOURCE);
  } catch {
    throw new HttpError(502, 'Не удалось связаться с каталогом FreeToGame');
  }
  if (!res.ok) throw new HttpError(502, `Каталог FreeToGame ответил ${res.status}`);
  const list = await res.json();
  if (!Array.isArray(list)) throw new HttpError(502, 'Неожиданный формат ответа каталога');

  const upsert = db.prepare(`
    INSERT INTO games (external_id, title, genre, platform, publisher, developer, release_date, thumbnail, description)
    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    ON CONFLICT(external_id) DO UPDATE SET
      title = excluded.title, genre = excluded.genre, platform = excluded.platform,
      publisher = excluded.publisher, developer = excluded.developer,
      release_date = excluded.release_date, thumbnail = excluded.thumbnail,
      description = excluded.description
  `);

  let saved = 0;
  db.exec('BEGIN');
  try {
    for (const g of list) {
      if (!g || typeof g.id !== 'number' || typeof g.title !== 'string') continue;
      upsert.run(
        g.id, g.title, text(g.genre), text(g.platform), text(g.publisher),
        text(g.developer), text(g.release_date), text(g.thumbnail), text(g.short_description)
      );
      saved++;
    }
    db.exec('COMMIT');
  } catch (e) {
    db.exec('ROLLBACK');
    throw e;
  }
  return { received: list.length, saved };
}
