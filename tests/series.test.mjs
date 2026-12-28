// Séries individuais da musculação e o tempo (informado ou estimado pelas séries).
import test, { before, after } from "node:test";
import assert from "node:assert/strict";
import { iniciarServidor } from "./helpers/servidor.mjs";
import { entrar, chave } from "./helpers/cliente.mjs";
import { seriesDoPlano, resumoSeries } from "../public/comum/series.js";
import { tempoMusculacao } from "../public/comum/calculo.js";
import { hojeBrasil, somarDias } from "../public/comum/datas.js";

let srv, c;
before(async () => {
  srv = await iniciarServidor();
  c = await entrar(srv);
  await c.post("/api/perfil", { altura_cm: 175, nascimento: "1999-05-10", sexo: "homem", kg: 80 });
});
after(async () => { await srv?.parar(); });

const data = somarDias(hojeBrasil(), -3);
const dia = async (d = data) => (await c.get("/api/dia?data=" + d)).json;
const marcar = (nome, series, extra = {}) => c.post("/api/exercicios", { data, nome, series, chave_envio: chave(), ...extra });
const s = (reps, peso_kg) => ({ reps, peso_kg });
const SUPINO = [s(12, 20), s(12, 20), s(12, 25), s(12, 25)];

test("plano vira séries e o resumo junta as iguais", () => {
  assert.deepEqual(seriesDoPlano("3x10"), Array(3).fill({ reps: 10, peso_g: null }));
  assert.deepEqual(seriesDoPlano("3 séries"), Array(3).fill({ reps: null, peso_g: null }));
  assert.equal(resumoSeries([20000, 20000, 25000, 25000].map((peso_g) => ({ reps: 12, peso_g }))), "2x12 com 20 kg, 2x12 com 25 kg");
});
test("tempo informado vence o estimado; sem ele, 3 min por série", () => {
  const exercicios = [{ series: [1, 2, 3, 4] }, { series: [1, 2] }];
  assert.deepEqual(tempoMusculacao(0, exercicios), { minutos: 18, estimado: true });
  assert.deepEqual(tempoMusculacao(50, exercicios), { minutos: 50, estimado: false });
  assert.deepEqual(tempoMusculacao(0, []), { minutos: 0, estimado: false });
});

test("séries com pesos diferentes, adicionar e remover série", async () => {
  const antes = (await dia()).resumo.gasto;
  assert.equal((await marcar("Supino máquina", SUPINO)).status, 200);
  let d = await dia();
  assert.equal(resumoSeries(d.exercicios[0].series), "2x12 com 20 kg, 2x12 com 25 kg");
  assert.equal(d.resumo.tempoEstimado, true);
  assert.equal(d.resumo.musculacaoMin, 12);
  assert.equal(d.resumo.gasto - antes, 2.5 * 80 * (12 / 60));
  await marcar("Supino máquina", [...SUPINO, s(10, 27.5)]); // adiciona
  assert.equal((await dia()).exercicios[0].series.length, 5);
  await marcar("Supino máquina", SUPINO.slice(1)); // remove
  d = await dia();
  assert.equal(d.exercicios.length, 1);
  assert.equal(resumoSeries(d.exercicios[0].series), "1x12 com 20 kg, 2x12 com 25 kg");
  const historico = (await c.get("/api/treino/historico")).json.dias[0];
  assert.equal(resumoSeries(historico.exercicios[0].series), "1x12 com 20 kg, 2x12 com 25 kg");
  assert.equal((await dia(somarDias(data, 1))).ultimasCargas["Supino máquina"].series.length, 3);
});

const concluir = (extra = {}, d = data) => c.post("/api/dia", { data: d, concluir_treino: true, ...extra });

test("concluir treino sem tempo usa a estimativa", async () => {
  assert.equal((await concluir()).status, 200);
  const d = await dia();
  assert.equal(d.resumo.treinos[0].concluido, true);
  assert.deepEqual([d.resumo.musculacaoMin, d.resumo.tempoEstimado], [9, true]);
});

test("concluir treino com tempo: o informado vence, e dá para corrigir", async () => {
  await concluir({ musculacao_min: 45 });
  let r = (await dia()).resumo;
  assert.deepEqual([r.musculacaoMin, r.tempoEstimado], [45, false]);
  await concluir({ musculacao_min: 50 });
  assert.equal((await dia()).resumo.musculacaoMin, 50);
  await concluir({ musculacao_min: null });
  r = (await dia()).resumo;
  assert.deepEqual([r.musculacaoMin, r.tempoEstimado], [9, true]);
});

test("concluir sem exercício e sem tempo é recusado", async () => {
  const outro = somarDias(data, -1);
  assert.equal((await concluir({}, outro)).json.error, "nada_feito");
  assert.deepEqual((await dia(outro)).resumo.treinos, []);
});

test("exercício desmarcado não conta", async () => {
  await c.post("/api/exercicios/cancelar", { id: (await dia()).exercicios[0].id });
  const r = (await dia()).resumo;
  assert.deepEqual([r.musculacaoMin, r.tempoEstimado], [0, false]);
});

test("adicionar-exercicio-repetido-nao-apaga-series", async () => {
  await marcar("Peck deck", [s(12, 41.25)]);
  const r = await marcar(" peck DECK ", [s(null, null)], { novo: true });
  assert.equal(r.json.error, "exercicio_ja_marcado");
  const d = await dia();
  assert.deepEqual(d.exercicios.map((e) => [e.nome, e.series]), [["Peck deck", [{ reps: 12, peso_g: 41250 }]]]);
});

test("serie-invalida-nao-grava", async () => {
  for (const series of [[], [s(0, 10)], [s(10, -1)], Array(31).fill(s(1, 1))]) assert.equal((await marcar("Rosca direta", series)).status, 400);
  assert.ok(!(await dia()).exercicios.some((e) => e.nome === "Rosca direta"));
});
