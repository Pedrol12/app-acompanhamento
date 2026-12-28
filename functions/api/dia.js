// GET /api/dia?data=&tela= devolve o dia (tela=hoje ou treino: só o que ela usa). POST muda as marcas do dia: fechado, so_agua ou concluir_treino
// (de um treino, com o tempo total em musculacao_min, opcional).
import { rotaGet, rotaPost, dataDeRegistro, inteiro, opcional, recusar } from "../_lib/validacao.js";
import { montarDia } from "../_lib/dia.js";
import { gravarDia, desfazerConclusao } from "../_lib/banco.js";
import { treinoDoPedido, exerciciosDoDia } from "../_lib/treino.js";
import { hojeBrasil } from "../../public/comum/datas.js";
import { MARCA_BEBIDA } from "../../public/comum/bebidas.js";

// Verdadeiro nos itens de comida que na verdade são bebida com calorias ("Outro" e "Dizer o que comi").
const MARCADA = "instr(' · ' || COALESCE(detalhe, '') || ' · ', ' · " + MARCA_BEBIDA + " · ') > 0";

export const onRequestGet = rotaGet((env, q) => montarDia(env, dataDeRegistro(q.get("data") || hojeBrasil()), ["hoje", "treino"].includes(q.get("tela")) ? q.get("tela") : null));

export const onRequestPost = rotaPost(async (env, c) => {
  const data = dataDeRegistro(c.data);
  if (typeof c.fechado === "boolean") {
    if (c.fechado) {
      const comida = await env.DB.prepare("SELECT 1 FROM registros WHERE data = ? AND tipo <> 'bebida' AND NOT " + MARCADA + " AND cancelado_em IS NULL").bind(data).first();
      if (!comida) recusar("sem_comida", 409);
    }
    await gravarDia(env, data, "fechado", Number(c.fechado));
  } else if (typeof c.so_agua === "boolean") {
    if (c.so_agua) {
      const outra = await env.DB.prepare("SELECT 1 FROM registros WHERE data = ? AND ((tipo = 'bebida' AND nome <> 'Água') OR " + MARCADA + ") AND cancelado_em IS NULL").bind(data).first();
      if (outra) recusar("ja_tem_bebida", 409);
    }
    await gravarDia(env, data, "so_agua", Number(c.so_agua));
  } else if (c.concluir_treino === true) {
    const treino = treinoDoPedido(c.treino, data);
    const minutos = opcional(c.musculacao_min, (v) => inteiro(v, 1, 600, "minutos_invalidos"));
    if (minutos === null && !(await exerciciosDoDia(env, data)).some((e) => e.treino === treino)) recusar("nada_feito", 409);
    await env.DB.prepare("INSERT INTO treinos_dia (data, treino, musculacao_min, concluido) VALUES (?, ?, ?, 1) ON CONFLICT (data, treino) DO UPDATE SET musculacao_min = excluded.musculacao_min, concluido = 1")
      .bind(data, treino, minutos ?? 0).run();
  } else if (c.concluir_treino === false) await desfazerConclusao(env, data, treinoDoPedido(c.treino, data));
  else recusar("nada_para_mudar");
});
