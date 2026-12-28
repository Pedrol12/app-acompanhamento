// Cálculo (homem, mulher, treino, sem perfil) e regras puras do desafio.
import test from "node:test";
import assert from "node:assert/strict";
import { idade, repouso, pesoDoDia, resumoDoDia } from "../public/comum/calculo.js";
import { metaDoDia, sequencia } from "../functions/_lib/desafio.js";

const perfil = { altura_cm: 175, nascimento: "2000-06-15", sexo: "homem", fator: 1.2 };
const pesos = [{ data: "2027-01-04", peso_g: 80000 }, { data: "2027-01-11", peso_g: 79000 }];
const base = { data: "2027-01-05", perfil, pesos, registros: [{ kcal: 500, proteina: 30 }], cardios: [], treinos: [], fechado: false };

test("repouso de homem e mulher", () => {
  assert.equal(repouso({ kg: 80, altura_cm: 175, anos: 26, sexo: "homem" }), 1768.75);
  assert.equal(repouso({ kg: 60, altura_cm: 165, anos: 30, sexo: "mulher" }), 1320.25);
  assert.equal(idade("2000-06-15", "2027-06-14"), 26);
  assert.equal(idade("2000-06-15", "2027-06-15"), 27);
});
test("peso: o último até o dia; antes do primeiro, o primeiro", () => {
  assert.equal(pesoDoDia(pesos, "2027-01-10"), 80);
  assert.equal(pesoDoDia(pesos, "2027-02-01"), 79);
  assert.equal(pesoDoDia(pesos, "2026-12-01"), 80);
});
test("gasto com treino: repouso x 1,2 + (MET - 1) x kg x horas", () => {
  const semTreino = resumoDoDia(base);
  assert.equal(semTreino.gasto, 1768.75 * 1.2);
  assert.equal(semTreino.deficit, 1768.75 * 1.2 - 500);
  const com = resumoDoDia({ ...base, treinos: [{ treino: "peito", exercicios: [], musculacaoMin: 60 }], cardios: [{ met: 9, minutos: 30 }] });
  assert.equal(com.gasto - semTreino.gasto, 2.5 * 80 + 8 * 80 * 0.5);
});
test("sem perfil não inventa número e diz o que falta", () => {
  const r = resumoDoDia({ ...base, perfil: null, pesos: [] });
  assert.equal(r.gasto, null);
  assert.equal(r.deficit, null);
  assert.deepEqual(r.falta, ["altura", "data de nascimento", "sexo", "peso"]);
});
test("meta do desafio sobe 1 por semana e congela depois de dor", () => {
  assert.equal(metaDoDia("2027-01-04", "2027-01-04"), 10);
  assert.equal(metaDoDia("2027-01-04", "2027-01-10"), 10);
  assert.equal(metaDoDia("2027-01-04", "2027-01-11"), 11);
  assert.equal(metaDoDia("2027-01-04", "2027-01-25"), 13);
  assert.equal(metaDoDia("2027-01-04", "2027-01-11", ["2027-01-06"]), 10);
  assert.equal(metaDoDia("2027-01-04", "2027-01-25", ["2027-01-06"]), 12);
});
test("sequência: hoje sem anotação não zera; hoje falho zera", () => {
  const ok = (data) => ({ data, flexao: "tudo", abdominal: "tudo" });
  const linhas = [ok("2027-01-04"), ok("2027-01-05")];
  assert.equal(sequencia(linhas, "2027-01-06"), 2);
  assert.equal(sequencia([...linhas, { data: "2027-01-06", flexao: "tudo", abdominal: null }], "2027-01-06"), 2);
  assert.equal(sequencia([...linhas, ok("2027-01-06")], "2027-01-06"), 3);
  assert.equal(sequencia([...linhas, { data: "2027-01-06", flexao: "parte", abdominal: "tudo" }], "2027-01-06"), 0);
  assert.equal(sequencia(linhas, "2027-01-07"), 0);
});
