// Acesso: sessão, senha errada, limite de tentativas e origem do pedido, com banco isolado.
import test, { before, after } from "node:test";
import assert from "node:assert/strict";
import { iniciarServidor, SENHA } from "./helpers/servidor.mjs";
import { Cliente, entrar } from "./helpers/cliente.mjs";

let srv;
before(async () => { srv = await iniciarServidor(); });
after(async () => { await srv?.parar(); });

test("sem login, nada de /api passa", async () => {
  const c = new Cliente(srv.url);
  assert.equal((await c.get("/api/conta/eu")).status, 401);
  assert.equal((await c.post("/api/conta/sair")).status, 401);
});
test("entra, o cookie é protegido e sair encerra", async () => {
  const c = new Cliente(srv.url);
  const r = await c.post("/api/conta/entrar", { senha: SENHA });
  assert.equal(r.status, 200);
  assert.match(r.setCookie, /HttpOnly; SameSite=Strict; Max-Age=2592000/);
  assert.equal((await c.get("/api/conta/eu")).status, 200);
  await c.post("/api/conta/sair");
  assert.equal((await c.get("/api/conta/eu")).status, 401);
});
test("cookie alterado não vale", async () => {
  const c = await entrar(srv);
  c.cookie = c.cookie.replace("=", "=x");
  assert.equal((await c.get("/api/conta/eu")).status, 401);
});
test("5 senhas erradas travam aquele IP, mesmo em paralelo", async () => {
  const c = new Cliente(srv.url, "203.0.113.50");
  const r = await Promise.all(Array.from({ length: 8 }, () => c.post("/api/conta/entrar", { senha: "errada" })));
  assert.equal(r.filter((x) => x.status === 401).length, 5);
  assert.equal(r.filter((x) => x.status === 429).length, 3);
});
test("escrita vinda de outro site é recusada", async () => {
  const r = await new Cliente(srv.url).post("/api/conta/entrar", { senha: SENHA }, { Origin: "https://outro.example" });
  assert.equal(r.status, 403);
});
