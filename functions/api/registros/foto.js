// POST /api/registros/foto: grava itens já conferidos por ele. origem: foto, texto ou audio (estimados pela IA) ou
// manual (digitado, só dentro de uma refeição). Com "refeicao", os itens juntos valem como aquela refeição.
import { rotaPost, dataDeRegistro, chaveEnvio, numero, opcional, nomeLimpo, recusar } from "../../_lib/validacao.js";
import { gravarDia } from "../../_lib/banco.js";
import { gravarItens, envioJaGravado } from "../../_lib/refeicao.js";
import { REFEICOES } from "../../../public/comum/plano.js";
import { MARCA_BEBIDA, bebidaQueNaoAlimenta } from "../../../public/comum/bebidas.js";

const ORIGENS = { foto: "foto, estimativa", texto: "texto, estimativa", audio: "áudio, estimativa", manual: "" };

export const onRequestPost = rotaPost(async (env, c) => {
  const data = dataDeRegistro(c.data);
  const chave = chaveEnvio(c.chave_envio);
  const refeicao = c.refeicao ?? null;
  if (refeicao !== null && !REFEICOES.some(([id]) => id === refeicao)) recusar("refeicao_invalida");
  const origem = c.origem ?? "foto";
  if (!Object.hasOwn(ORIGENS, origem) || (origem === "manual" && !refeicao)) recusar("tipo_invalido");
  if (!Array.isArray(c.itens) || !c.itens.length || c.itens.length > 20) recusar("sem_itens");
  const bebida = (i) => i?.bebida === true && bebidaQueNaoAlimenta(String(i.nome), Number(i.proteina));
  const itens = c.itens.map((i, n) => ({
    nome: nomeLimpo(i?.nome),
    detalhe: [typeof i.porcao === "string" ? i.porcao.trim().slice(0, 80) : "", bebida(i) ? MARCA_BEBIDA : "", ORIGENS[origem]].filter(Boolean).join(" · "),
    kcal: numero(i.kcal, 0, 5000, "kcal_invalida"),
    proteina: opcional(i.proteina, (v) => numero(v, 0, 500, "proteina_invalida")),
    chave: chave + ":" + n,
    refeicao: refeicao && refeicao + "#" + n,
  }));
  if (await envioJaGravado(env, chave)) return;
  const r = await gravarItens(env, {
    data, tipo: refeicao ? "refeicao" : "alimento", refeicao, itens, chave,
    livre: c.livre === true ? 1 : 0, origem: origem === "manual" ? null : origem,
  });
  if (c.itens.some(bebida)) await gravarDia(env, data, "so_agua", 0);
  return r;
});
