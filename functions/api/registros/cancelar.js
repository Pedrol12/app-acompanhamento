// POST /api/registros/cancelar { id }: marca como cancelado (nada se apaga) e reabre o dia se estava fechado.
// Item de uma refeição leva junto os outros itens dela (desfazer a refeição tira tudo).
import { rotaPost } from "../../_lib/validacao.js";
import { cancelar, reabrirDia } from "../../_lib/banco.js";
import { refeicaoBase } from "../../../public/comum/plano.js";

export const onRequestPost = rotaPost(async (env, c) => {
  await cancelar(env, "registros", c.id);
  const { data, refeicao } = await env.DB.prepare("SELECT data, refeicao FROM registros WHERE id = ?").bind(c.id).first();
  if (refeicao) {
    const base = refeicaoBase(refeicao);
    await env.DB.prepare("UPDATE registros SET cancelado_em = ? WHERE data = ? AND cancelado_em IS NULL AND (refeicao = ? OR (refeicao >= ? AND refeicao < ?))")
      .bind(Date.now(), data, base, base + "#", base + "$").run();
  }
  return { reabriu: await reabrirDia(env, data) };
});
