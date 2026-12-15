import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import { openDb } from '../src/db.js';
import { createApp } from '../src/app.js';

const SECRET = 'test-secret';
let server;
let base;
let db;

const fakeCatalog = async () => ({
  ok: true,
  json: async () => [
    { id: 1, title: 'Portal 2', genre: 'Puzzle', platform: 'PC', publisher: 'Valve', developer: 'Valve', release_date: '2011-04-19', thumbnail: 't1', short_description: 'Puzzle game' },
    { id: 2, title: 'Hades', genre: 'Roguelike', platform: 'PC', publisher: 'Supergiant', developer: 'Supergiant', release_date: '2020-09-17', thumbnail: 't2', short_description: 'Roguelike' },
  ],
});

async function call(method, path, { token, body } = {}) {
  const res = await fetch(base + path, {
    method,
    headers: {
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  return { status: res.status, data: text ? JSON.parse(text) : null };
}

async function register(name) {
  const r = await call('POST', '/api/auth/register', {
    body: { username: name, email: `${name}@example.com`, password: 'password123' },
  });
  assert.equal(r.status, 201);
  return { token: r.data.token, id: r.data.user.id };
}

before(async () => {
  db = openDb(':memory:');
  const { createApp: make } = await import('../src/app.js');
  const app = make(db, { jwtSecret: SECRET, fetchImpl: fakeCatalog });
  await new Promise((resolve) => {
    server = app.listen(0, '127.0.0.1', () => {
      base = `http://127.0.0.1:${server.address().port}`;
      resolve();
    });
  });
});

after(() => server.close());

test('регистрация, вход и проверка ошибок', async () => {
  const a = await register('alice');
  assert.ok(a.token);

  const dup = await call('POST', '/api/auth/register', {
    body: { username: 'alice', email: 'other@example.com', password: 'password123' },
  });
  assert.equal(dup.status, 409);

  const short = await call('POST', '/api/auth/register', {
    body: { username: 'bob', email: 'bob@example.com', password: '123' },
  });
  assert.equal(short.status, 400);

  const badLogin = await call('POST', '/api/auth/login', { body: { username: 'alice', password: 'wrong-pass' } });
  assert.equal(badLogin.status, 401);
  assert.equal(badLogin.data.error, 'Неверный логин или пароль');

  const ok = await call('POST', '/api/auth/login', { body: { username: 'alice', password: 'password123' } });
  assert.equal(ok.status, 200);

  const me = await call('GET', '/api/auth/me', { token: a.token });
  assert.equal(me.data.user.username, 'alice');
  assert.equal(me.data.user.role, 'user');
});

test('сессия: без токена и с испорченным токеном', async () => {
  const noToken = await call('GET', '/api/auth/me');
  assert.equal(noToken.status, 401);
  const broken = await call('GET', '/api/auth/me', { token: 'abc.def.ghi' });
  assert.equal(broken.status, 401);
});

test('каталог: импорт только для администратора', async () => {
  const user = await register('carol');
  const denied = await call('POST', '/api/admin/catalog/import', { token: user.token });
  assert.equal(denied.status, 403);
  const anon = await call('POST', '/api/admin/catalog/import');
  assert.equal(anon.status, 401);

  db.prepare("UPDATE users SET role = 'admin' WHERE id = ?").run(user.id);
  const imported = await call('POST', '/api/admin/catalog/import', { token: user.token });
  assert.equal(imported.status, 200);
  assert.equal(imported.data.saved, 2);

  await call('POST', '/api/admin/catalog/import', { token: user.token });
  const list = await call('GET', '/api/games');
  assert.equal(list.data.total, 2);
});

test('поиск по каталогу и неизвестная игра', async () => {
  const found = await call('GET', '/api/games?q=portal');
  assert.equal(found.data.total, 1);
  assert.equal(found.data.items[0].title, 'Portal 2');

  const none = await call('GET', '/api/games?q=Fake%20Game');
  assert.equal(none.data.total, 0);

  const wildcard = await call('GET', '/api/games?q=%25');
  assert.equal(wildcard.data.total, 0, '% в поиске не должен работать как wildcard');
});

test('трекер: добавление только из каталога, без дублей', async () => {
  const alice = await call('POST', '/api/auth/login', { body: { username: 'alice', password: 'password123' } });
  const token = alice.data.token;
  const portal = (await call('GET', '/api/games?q=portal')).data.items[0];

  const notInCatalog = await call('POST', '/api/me/entries', {
    token, body: { gameId: 999, status: 'PLAYING' },
  });
  assert.equal(notInCatalog.status, 404);

  const created = await call('POST', '/api/me/entries', {
    token,
    body: { gameId: portal.id, status: 'COMPLETED', hours: 12.34, rating: 9, review: '  Отличная головоломка  ' },
  });
  assert.equal(created.status, 201);
  assert.equal(created.data.hours, 12.3);
  assert.equal(created.data.review, 'Отличная головоломка');

  const dup = await call('POST', '/api/me/entries', { token, body: { gameId: portal.id, status: 'PLANNED' } });
  assert.equal(dup.status, 409);

  const badStatus = await call('POST', '/api/me/entries', { token, body: { gameId: 2, status: 'WINNING' } });
  assert.equal(badStatus.status, 400);

  const badRating = await call('POST', '/api/me/entries', { token, body: { gameId: 2, status: 'PLAYING', rating: 11 } });
  assert.equal(badRating.status, 400);
});

test('средние часы, обзоры и сортировка по рейтингу', async () => {
  const bob = await register('bob2');
  const bobEntry = await call('POST', '/api/me/entries', {
    token: bob.token, body: { gameId: 1, status: 'COMPLETED', hours: 4, rating: 6, review: 'Коротко, но неплохо' },
  });
  assert.equal(bobEntry.status, 201);

  const alice = (await call('POST', '/api/auth/login', { body: { username: 'alice', password: 'password123' } })).data;
  const aliceEntry = (await call('GET', '/api/me/entries', { token: alice.token })).data.items
    .find((e) => e.gameId === 1);

  const game = await call('GET', '/api/games/1');
  assert.equal(game.data.stats.players, 2);
  assert.equal(game.data.stats.avgHours, 8.2, 'среднее (12.3 + 4) / 2');
  assert.equal(game.data.stats.reviews, 2);

  await call('PUT', `/api/reviews/${bobEntry.data.id}/vote`, { token: alice.token, body: { value: 1 } });
  await call('PUT', `/api/reviews/${aliceEntry.id}/vote`, { token: bob.token, body: { value: -1 } });

  const reviews = await call('GET', '/api/games/1/reviews?sort=top');
  assert.equal(reviews.data.items[0].author, 'bob2', 'отзыв с плюсом выше');
  assert.equal(reviews.data.items[0].score, 1);
  assert.equal(reviews.data.items[1].author, 'alice');
  assert.equal(reviews.data.items[1].score, -1, 'отзыв с минусом ниже');

  const anonView = await call('GET', '/api/games/1/reviews');
  assert.equal(anonView.data.items[0].myVote, 0);
});

test('голоса: один голос на отзыв, смена и отмена, нельзя за себя', async () => {
  const alice = (await call('POST', '/api/auth/login', { body: { username: 'alice', password: 'password123' } })).data;
  const bob = (await call('POST', '/api/auth/login', { body: { username: 'bob2', password: 'password123' } })).data;
  const bobEntry = (await call('GET', '/api/me/entries', { token: bob.token })).data.items[0];

  const first = await call('PUT', `/api/reviews/${bobEntry.id}/vote`, { token: alice.token, body: { value: 1 } });
  assert.equal(first.data.score, 1);
  const again = await call('PUT', `/api/reviews/${bobEntry.id}/vote`, { token: alice.token, body: { value: 1 } });
  assert.equal(again.data.score, 1, 'второй голос того же пользователя не засчитывается');

  const flipped = await call('PUT', `/api/reviews/${bobEntry.id}/vote`, { token: alice.token, body: { value: -1 } });
  assert.equal(flipped.data.score, -1);
  assert.equal(flipped.data.myVote, -1);

  const removed = await call('PUT', `/api/reviews/${bobEntry.id}/vote`, { token: alice.token, body: { value: 0 } });
  assert.equal(removed.data.score, 0);

  const self = await call('PUT', `/api/reviews/${bobEntry.id}/vote`, { token: bob.token, body: { value: 1 } });
  assert.equal(self.status, 403);

  const badValue = await call('PUT', `/api/reviews/${bobEntry.id}/vote`, { token: alice.token, body: { value: 5 } });
  assert.equal(badValue.status, 400);
});

test('редактирование и удаление своей записи; чужая недоступна', async () => {
  const alice = (await call('POST', '/api/auth/login', { body: { username: 'alice', password: 'password123' } })).data;
  const bob = (await call('POST', '/api/auth/login', { body: { username: 'bob2', password: 'password123' } })).data;
  const aliceEntry = (await call('GET', '/api/me/entries', { token: alice.token })).data.items[0];

  const foreign = await call('PATCH', `/api/me/entries/${aliceEntry.id}`, { token: bob.token, body: { hours: 1 } });
  assert.equal(foreign.status, 404);

  const updated = await call('PATCH', `/api/me/entries/${aliceEntry.id}`, { token: alice.token, body: { hours: 20, review: null } });
  assert.equal(updated.data.hours, 20);
  assert.equal(updated.data.review, null);

  const reviews = await call('GET', '/api/games/1/reviews');
  assert.equal(reviews.data.total, 1);

  const del = await call('DELETE', `/api/me/entries/${aliceEntry.id}`, { token: alice.token });
  assert.equal(del.status, 204);
  const game = await call('GET', '/api/games/1');
  assert.equal(game.data.stats.players, 1);
});

test('администратор редактирует и удаляет игру', async () => {
  const admin = (await call('POST', '/api/auth/login', { body: { username: 'carol', password: 'password123' } })).data;
  const edited = await call('PATCH', '/api/admin/games/2', { token: admin.token, body: { title: 'Hades (edited)' } });
  assert.equal(edited.data.title, 'Hades (edited)');

  const deleted = await call('DELETE', '/api/admin/games/2', { token: admin.token });
  assert.equal(deleted.status, 204);
  assert.equal((await call('GET', '/api/games/2')).status, 404);
});
