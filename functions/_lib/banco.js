// Consultas ao D1 usadas por mais de uma rota (sempre com bind). Cancelados nunca voltam.
import { recusar, inteiro } from "./validacao.js";

export const perfilAtual = (env) => env.DB.prepare("SELECT * FROM perfil WHERE id = 1").first();
export const inicioDoDesafio = async (env) => (await env.DB.prepare("SELECT data FROM desafio_inicio WHERE id = 1").first())?.data ?? null;
// Lançar ou desfazer comida ou bebida depois de fechar o dia reabre o dia. Devolve true se reabriu.
export async function reabrirDia(env, data) {
  const r = await env.DB.prepare("UPDATE dias SET fechado = 0 WHERE data = ? AND fechado = 1").bind(data).run();
  return r.meta.changes > 0;
}
export const pesosAtivos = async (env) =>
  (await env.DB.prepare("SELECT id, data, peso_g FROM pesos WHERE cancelado_em IS NULL ORDER BY data").all()).results;

// Envio repetido: true se a chave já gravou. Se o que ela gravou foi cancelado, recusa.
export async function jaEnviado(env, tabela, chave) {
  const linha = await env.DB.prepare("SELECT cancelado_em FROM " + tabela + " WHERE chave_envio = ?").bind(chave).first();
  if (linha?.cancelado_em) recusar("envio_cancelado", 409);
  return Boolean(linha);
}
// Marca como cancelado (nada se apaga). tabela é sempre um texto fixo do código.
export async function cancelar(env, tabela, id) {
  inteiro(id, 1, Number.MAX_SAFE_INTEGER, "nao_encontrado");
  const r = await env.DB.prepare("UPDATE " + tabela + " SET cancelado_em = ? WHERE id = ? AND cancelado_em IS NULL").bind(Date.now(), id).run();
  if (!r.meta.changes) recusar("nao_encontrado", 404);
}
// Grava um peso; o anterior do mesmo dia fica cancelado. A mesma chave chegando duas vezes juntas não dá erro.
export async function gravarPeso(env, data, pesoG, chave) {
  const agora = Date.now();
  await env.DB.batch([
    env.DB.prepare("UPDATE pesos SET cancelado_em = ?1 WHERE data = ?2 AND cancelado_em IS NULL AND (?3 IS NULL OR chave_envio IS NULL OR chave_envio <> ?3)").bind(agora, data, chave),
    env.DB.prepare("INSERT INTO pesos (data, peso_g, criado_em, chave_envio) VALUES (?, ?, ?, ?) ON CONFLICT DO NOTHING").bind(data, pesoG, agora, chave),
  ]);
}
// Tira o tempo informado e a marca de concluído de um treino.
export function desfazerConclusao(env, data, treino) {
  return env.DB.prepare("UPDATE treinos_dia SET musculacao_min = 0, concluido = 0 WHERE data = ? AND treino = ?").bind(data, treino).run();
}
// Liga ou ajusta um campo do dia. campo é sempre um texto fixo do código.
export function gravarDia(env, data, campo, valor) {
  return env.DB.prepare("INSERT INTO dias (data, " + campo + ") VALUES (?, ?) ON CONFLICT (data) DO UPDATE SET " + campo + " = excluded." + campo).bind(data, valor).run();
}
