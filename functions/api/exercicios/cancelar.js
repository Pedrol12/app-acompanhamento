// POST /api/exercicios/cancelar { id }: marca como cancelado (nada se apaga). Sem nenhum exercício no treino, ele
// deixa de estar concluído e o tempo informado não conta mais.
import { rotaPost } from "../../_lib/validacao.js";
import { cancelar, desfazerConclusao } from "../../_lib/banco.js";
import { exerciciosDoDia } from "../../_lib/treino.js";

export const onRequestPost = rotaPost(async (env, c) => {
  await cancelar(env, "exercicios", c.id);
  const { data, treino } = await env.DB.prepare("SELECT data, treino FROM exercicios WHERE id = ?").bind(c.id).first();
  if (!(await exerciciosDoDia(env, data)).some((e) => e.treino === treino)) await desfazerConclusao(env, data, treino);
});
