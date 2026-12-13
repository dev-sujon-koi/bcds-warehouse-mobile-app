// Applies every SQL file in migrations/ in name order.
// The password is read from SUPABASE_DB_PASSWORD and never stored.
//   SUPABASE_DB_PASSWORD=... npm run migrate
import { readdirSync, readFileSync } from "node:fs";
import pg from "pg";

const password = process.env.SUPABASE_DB_PASSWORD;
if (!password) throw new Error("Set SUPABASE_DB_PASSWORD first.");

const client = new pg.Client({
  host: process.env.SUPABASE_DB_HOST ?? "aws-0-ap-northeast-2.pooler.supabase.com",
  port: Number(process.env.SUPABASE_DB_PORT ?? 5432), // session pooler
  user: process.env.SUPABASE_DB_USER ?? "postgres.ilslutdovyjnvaqexikq",
  database: "postgres",
  password,
  ssl: { rejectUnauthorized: false },
});

await client.connect();
const dir = new URL("./migrations/", import.meta.url);
for (const file of readdirSync(dir).filter((f) => f.endsWith(".sql")).sort()) {
  process.stdout.write(`Applying ${file} ... `);
  await client.query(readFileSync(new URL(file, dir), "utf8"));
  console.log("ok");
}
await client.end();
