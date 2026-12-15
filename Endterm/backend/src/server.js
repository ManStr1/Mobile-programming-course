import { openDb } from './db.js';
import { createApp } from './app.js';
import { loadJwtSecret } from './auth.js';

const port = Number(process.env.PORT || 3000);
const host = process.env.HOST || '0.0.0.0';

const db = openDb();
const app = createApp(db, { jwtSecret: loadJwtSecret() });
app.listen(port, host, () => {
  console.log(`GameTracker API: http://${host}:${port}`);
});
