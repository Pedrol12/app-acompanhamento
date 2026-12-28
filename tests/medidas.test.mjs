// Medidas do corpo: atualização parcial no mesmo dia, diferença, faixas, data futura e medida próxima da foto.
import test, { before, after } from "node:test";
import assert from "node:assert/strict";
import { iniciarServidor } from "./helpers/servidor.mjs";
import { entrar } from "./helpers/cliente.mjs";
import { comparacoes, medidaProxima } from "../public/comum/medidas.js";
import { hojeBrasil, somarDias } from "../public/comum/datas.js";

let srv, c;
before(async () => { srv = await iniciarServidor(); c = await entrar(srv); });
after(async () => { await srv?.parar(); });

const hoje = hojeBrasil();
const anotar = (extra, data = hoje) => c.post("/api/medidas", { data, ...extra });
const lista = async () => (await c.get("/api/medidas")).json.medidas;

test("anotar de novo no mesmo dia muda só o que foi preenchido; desfazer marca cancelado", async () => {
  await anotar({ cintura: 92, braco: 33.5 });
  await Promise.all([anotar({ cintura: 91.5 }), anotar({ cintura: 91.5 })]);
  const [r, ...resto] = await lista();
  assert.equal(resto.length, 0);
  assert.deepEqual([r.cintura_mm, r.braco_mm, r.peito_mm], [915, 335, null]);
  await c.post("/api/medidas/cancelar", { id: r.id });
  assert.deepEqual(await lista(), []);
  assert.equal(srv.sql("SELECT COUNT(*) AS n FROM medidas")[0].n, 1);
  await anotar({ coxa: 55 });
  assert.equal((await lista())[0].cintura_mm, null);
});

test("faixas, nada preenchido e data futura são recusados", async () => {
  for (const [campo, ruim] of [["cintura", 39.9], ["peito", 201], ["braco", 71], ["coxa", 24]]) assert.equal((await anotar({ [campo]: ruim })).json.error, campo + "_invalida");
  assert.equal((await anotar({ cintura: null })).json.error, "sem_medida");
  assert.equal((await anotar({ cintura: 90 }, somarDias(hoje, 1))).json.error, "data_futura");
  assert.equal((await anotar({ cintura: 90 }, somarDias(hoje, -40))).status, 200);
});

test("diferença entre a primeira e a mais recente, sem julgar", () => {
  const r = (data, cintura_mm, braco_mm = null) => ({ data, cintura_mm, braco_mm, peito_mm: null, coxa_mm: null });
  assert.deepEqual(comparacoes([r("2027-01-01", 920, 330), r("2027-02-01", 900), r("2027-03-01", 870, 345)]), ["Cintura: 92 → 87 cm (−5)", "Braço: 33 → 34,5 cm (+1,5)"]);
  assert.deepEqual(comparacoes([r("2027-01-01", 920)]), ["Cintura: 92 cm"]);
});

test("medida próxima da foto: mesma data ou a mais perto até 7 dias", () => {
  const l = ["2027-01-01", "2027-01-20", "2027-01-24"].map((data) => ({ data }));
  assert.equal(medidaProxima(l, "2027-01-20").data, "2027-01-20");
  assert.equal(medidaProxima(l, "2027-01-08").data, "2027-01-01");
  assert.equal(medidaProxima(l, "2027-01-23").data, "2027-01-24");
  assert.equal(medidaProxima(l, "2027-01-09"), null);
});
