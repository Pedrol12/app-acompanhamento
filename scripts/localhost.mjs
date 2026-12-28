// `npm run dev`: aplica as migrações no banco local e abre o app. Nunca usa o banco da Cloudflare.
import { spawnSync, spawn } from "node:child_process";
import { existsSync } from "node:fs";
import { join, dirname } from "node:path";
import { fileURLToPath } from "node:url";

const raiz = join(dirname(fileURLToPath(import.meta.url)), "..");
const porta = Number(process.env.PORT || 8788);
if (!existsSync(join(raiz, ".dev.vars"))) {
  console.error("Falta o .dev.vars. Copie o .dev.vars.example e defina a senha.");
  process.exit(1);
}
const opcoes = { cwd: raiz, shell: true, stdio: "inherit" };
const r = spawnSync("npx wrangler d1 migrations apply DB --local", { ...opcoes, env: { ...process.env, CI: "1" } });
if (r.status !== 0) process.exit(r.status || 1);
spawn("npx wrangler pages dev --ip 127.0.0.1 --port " + porta, opcoes).on("exit", (c) => process.exit(c || 0));
