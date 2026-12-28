// Escolher o treino: treinos diferentes no mesmo dia não se misturam; tempo e gasto por treino; migração 0003.
import test, { before, after } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { DatabaseSync } from "node:sqlite";
import { iniciarServidor, RAIZ } from "./helpers/servidor.mjs";
import { entrar, chave } from "./helpers/cliente.mjs";
import { hojeBrasil, somarDias, inicioSemana } from "../public/comum/datas.js";

let srv, c;
before(async () => {
  srv = await iniciarServidor();
  c = await entrar(srv);
  await c.post("/api/perfil", { altura_cm: 175, nascimento: "1999-05-10", sexo: "homem", kg: 80 });
});
after(async () => { await srv?.parar(); });

const sabado = somarDias(inicioSemana(hojeBrasil()), -2);
const dia = async (data = sabado) => (await c.get("/api/dia?data=" + data)).json;
const marcar = (treino, nome, peso_kg, n = 3) => c.post("/api/exercicios", { data: sabado, treino, nome, series: Array(n).fill({ reps: 10, peso_kg }), chave_envio: chave() });
const concluir = (treino, musculacao_min) => c.post("/api/dia", { data: sabado, treino, concluir_treino: true, musculacao_min });
const doTreino = async (id) => (await dia()).resumo.treinos.find((t) => t.treino === id);

test("dois-treinos-no-mesmo-dia-nao-se-misturam-nem-se-sobrescrevem", async () => {
  await marcar("peito", "Prancha", 10);
  await marcar("perna", "Prancha", 20);
  const d = await dia();
  assert.deepEqual(d.exercicios.map((e) => [e.treino, e.nome, e.series[0].peso_g]), [["peito", "Prancha", 10000], ["perna", "Prancha", 20000]]);
  assert.equal((await marcar("braco", "X", 1)).json.error, "treino_invalido");
});

test("concluir e tempo valem por treino; o gasto do dia soma os treinos", async () => {
  const antes = (await dia()).resumo;
  await concluir("peito", 30);
  await concluir("perna", 60);
  const r = (await dia()).resumo;
  assert.deepEqual(r.treinos.map((t) => [t.treino, t.minutos, t.concluido]), [["peito", 30, true], ["perna", 60, true]]);
  assert.equal(r.musculacaoMin, 90);
  assert.equal(Math.round(r.gasto - antes.gasto), Math.round(2.5 * 80 * (90 - 18) / 60));
  const perna = (await dia()).exercicios.find((e) => e.treino === "perna");
  await c.post("/api/exercicios/cancelar", { id: perna.id });
  assert.equal(await doTreino("perna"), undefined);
  assert.equal((await doTreino("peito")).minutos, 30);
});

test("histórico é do treino aberto e a lista sabe a última vez", async () => {
  await marcar("costas", "Remada baixa", 30);
  const h = (await c.get("/api/treino/historico?treino=costas")).json;
  assert.deepEqual(h.dias[0].exercicios.map((e) => e.nome), ["Remada baixa"]);
  assert.deepEqual(h.ultimos, { peito: sabado, costas: sabado });
});

test("migracao-0003-liga-o-que-ja-existe-ao-treino-do-dia-da-semana", () => {
  const db = new DatabaseSync(":memory:");
  const aplicar = (n) => db.exec(readFileSync(join(RAIZ, "migrations", n), "utf8"));
  aplicar("0001_inicial.sql");
  aplicar("0002_ia.sql");
  // 2027-01-04 é segunda; os seguintes são terça a domingo.
  const dias = ["04", "05", "06", "07", "08", "09", "10"].map((n) => "2027-01-" + n);
  for (const d of dias) db.prepare("INSERT INTO exercicios (data, nome, criado_em) VALUES (?, 'Supino', 1)").run(d);
  db.prepare("INSERT INTO dias (data, musculacao_min, treino_concluido, ia_kcal, ia_assinatura) VALUES (?, 45, 1, 200, 'a')").run(dias[1]);
  aplicar("0003_treinos.sql");
  assert.deepEqual(db.prepare("SELECT treino FROM exercicios ORDER BY data").all().map((l) => l.treino), ["peito", "costas", "cardio", "perna", "cardio", "outro", "outro"]);
  assert.deepEqual({ ...db.prepare("SELECT * FROM treinos_dia").get() }, { data: dias[1], treino: "costas", musculacao_min: 45, concluido: 1, ia_kcal: 200, ia_assinatura: "a" });
  db.close();
});
