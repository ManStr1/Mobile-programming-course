import { openDb } from '../src/db.js';

const username = process.argv[2];
if (!username) {
  console.error('Использование: npm run make-admin -- <логин>');
  process.exit(1);
}
const db = openDb();
const result = db.prepare("UPDATE users SET role = 'admin' WHERE username = ?").run(username);
console.log(result.changes ? `Пользователь ${username} теперь администратор` : 'Пользователь не найден');
