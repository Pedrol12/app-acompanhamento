// Leitura dos exercícios com as suas séries (tabela exercicio_series) e o treino a que pertencem.
import { recusar } from "./validacao.js";
import { treinoPorId, treinoSugerido } from "../../public/comum/plano.js";
import { diaDaSemana } from "../../public/comum/datas.js";

export const treinoPadrao = (data) => treinoSugerido(diaDaSemana(data)) ?? "outro";
export function treinoDoPedido(v, data) {
  if (v === undefined || v === null) return treinoPadrao(data);
  return treinoPorId(v) ? v : recusar("treino_invalido");
}
// e.* para continuar lendo enquanto a coluna "treino" (0003) não existe.
const SQL = "SELECT e.*, s.reps, s.peso_g FROM exercicios e JOIN exercicio_series s ON s.exercicio_id = e.id WHERE e.cancelado_em IS NULL AND ";

// Devolve [{ id, data, treino, nome, series: [{ reps, peso_g }] }] na ordem pedida.
export async function exerciciosCom(env, filtro, ...valores) {
  const linhas = (await env.DB.prepare(SQL + filtro).bind(...valores).all()).results;
  const mapa = new Map();
  for (const l of linhas) {
    if (!mapa.has(l.id)) mapa.set(l.id, { id: l.id, data: l.data, treino: l.treino ?? treinoPadrao(l.data), nome: l.nome, series: [] });
    mapa.get(l.id).series.push({ reps: l.reps, peso_g: l.peso_g });
  }
  return [...mapa.values()];
}
export const exerciciosDoDia = (env, data) => exerciciosCom(env, "e.data = ? ORDER BY e.criado_em, e.id, s.ordem", data);

// Por nome, o último treino com peso antes do dia: { nome: { data, series } }.
export async function ultimosPesos(env, data) {
  const todos = await exerciciosCom(env, "e.data < ? ORDER BY e.data, e.criado_em, e.id, s.ordem", data);
  return Object.fromEntries(todos.filter((e) => e.series.some((s) => s.peso_g !== null)).map((e) => [e.nome, { data: e.data, series: e.series }]));
}
