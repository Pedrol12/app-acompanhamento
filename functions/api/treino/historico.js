// GET /api/treino/historico?treino=: os últimos 30 dias daquele treino (sem o parâmetro, de todos) e a data da
// última vez de cada um.
import { rotaGet, recusar } from "../../_lib/validacao.js";
import { exerciciosCom } from "../../_lib/treino.js";
import { treinoPorId } from "../../../public/comum/plano.js";

export const onRequestGet = rotaGet(async (env, q) => {
  const treino = q.get("treino");
  if (treino && !treinoPorId(treino)) recusar("treino_invalido");
  const lista = async (sql, ...v) => (await env.DB.prepare(sql).bind(...v).all()).results;
  const [exercicios, cardios, tempos] = await Promise.all([
    exerciciosCom(env, "e.data >= date('now', '-400 days') ORDER BY e.data DESC, e.criado_em, e.id, s.ordem"),
    lista("SELECT data, nome, minutos FROM cardios WHERE cancelado_em IS NULL ORDER BY data DESC, criado_em LIMIT 200"),
    lista("SELECT data, treino, musculacao_min FROM treinos_dia WHERE musculacao_min > 0 ORDER BY data DESC LIMIT 200"),
  ]);

  const ultimos = {};
  const vez = (id, data) => { if (!ultimos[id] || data > ultimos[id]) ultimos[id] = data; };
  exercicios.forEach((e) => vez(e.treino, e.data));
  tempos.forEach((t) => vez(t.treino, t.data));
  cardios.forEach((c) => vez("cardio", c.data));

  const dias = new Map();
  const dia = (data) => dias.get(data) || dias.set(data, { data, exercicios: [], cardios: [], musculacaoMin: 0 }).get(data);
  const doTreino = (x) => !treino || x.treino === treino;
  for (const e of exercicios.filter(doTreino)) dia(e.data).exercicios.push({ nome: e.nome, series: e.series });
  for (const t of tempos.filter(doTreino)) dia(t.data).musculacaoMin += t.musculacao_min;
  if (!treino || treino === "cardio") for (const c of cardios) dia(c.data).cardios.push({ nome: c.nome, minutos: c.minutos });
  return { ultimos, dias: [...dias.values()].sort((a, b) => b.data.localeCompare(a.data)).slice(0, 30) };
});
