// O plano de exemplo é o mesmo no servidor e no app Android; listas sem id repetido.
import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { REFEICOES, TREINOS, plano, pratosDaRefeicao, treinoPorId } from "../public/comum/plano.js";
import { ALIMENTOS } from "../public/comum/alimentos.js";
import { BEBIDAS } from "../public/comum/bebidas.js";

const android = JSON.parse(readFileSync(new URL("../android/app/src/main/assets/plano.json", import.meta.url), "utf8"));
const resumo = (lista) => lista.map((p) => [p.prato, p.nome, p.kcal, p.proteina]);

test("refeições e pratos iguais no servidor e no Android", () => {
  assert.deepEqual(REFEICOES, android.refeicoes.map((r) => [r.id, r.rotulo]));
  for (const [id] of REFEICOES) assert.deepEqual(resumo(pratosDaRefeicao(id)), resumo(android.pratos[id]), id);
});
test("alimentos e bebidas iguais nos dois e sem id repetido", () => {
  assert.deepEqual(ALIMENTOS, android.alimentos);
  assert.deepEqual(BEBIDAS, android.bebidas);
  for (const lista of [ALIMENTOS, BEBIDAS, TREINOS]) assert.equal(new Set(lista.map((x) => x.id)).size, lista.length);
});
test("todo treino sugerido existe", () => {
  for (const id of Object.values(plano.sugestao)) assert.ok(treinoPorId(id), id);
});
