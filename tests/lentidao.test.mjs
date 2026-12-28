// Lentidão no ar: cada consulta ao banco custa uma ida e volta (~140 ms). Em fila, a tela levava 2 s.
import { test } from "node:test";
import assert from "node:assert/strict";
import { montarDia } from "../functions/_lib/dia.js";

// Banco falso: cada consulta demora 20 ms; conta quantas "levas" uma depois da outra foram precisas.
function bancoLento() {
  let levas = 0, abertas = 0;
  const feitas = [];
  const esperar = async (v) => {
    if (abertas++ === 0) levas++;
    await new Promise((r) => setTimeout(r, 20));
    abertas--;
    return v;
  };
  const consulta = (sql) => (feitas.push(sql), {
    bind: () => consulta(sql),
    all: () => esperar({ results: [] }),
    first: () => esperar(/COUNT\(\*\) AS n/.test(sql) ? { n: 0 } : /MAX\(data\)/.test(sql) ? { data: null } : null),
  });
  return { env: { DB: { prepare: consulta } }, levas: () => levas, feitas };
}

test("tela-hoje-lenta-por-consultas-em-fila", async () => {
  const b = bancoLento();
  const d = await montarDia(b.env, "2026-12-28");
  assert.equal(d.data, "2026-12-28");
  assert.ok(b.levas() <= 2, "consultas em fila: " + b.levas() + " levas");
});

test("cada-tela-buscava-dados-que-nao-mostra", async () => {
  const hoje = bancoLento(), treino = bancoLento();
  const h = await montarDia(hoje.env, "2026-12-28", "hoje"), t = await montarDia(treino.env, "2026-12-28", "treino");
  assert.ok(!hoje.feitas.some((q) => /e\.data < \?/.test(q)), "Hoje leu todos os treinos antigos");
  assert.ok(!treino.feitas.some((q) => /alimentos_meus|FROM desafio|MAX\(data\)|livre = 1/.test(q)), "Treino leu dados da Hoje");
  assert.ok(h.desafio && h.meus && !("ultimasCargas" in h) && t.ultimasCargas && t.cardiosMeus && !("meus" in t));
});
