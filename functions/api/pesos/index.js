// GET /api/pesos lista os pesos; POST grava o peso de um dia (um por dia, o novo substitui).
import { rotaGet, rotaPost, dataDeRegistro, chaveEnvio, numero } from "../../_lib/validacao.js";
import { jaEnviado, pesosAtivos, gravarPeso } from "../../_lib/banco.js";

export const onRequestGet = rotaGet(async (env) => ({ pesos: await pesosAtivos(env) }));

export const onRequestPost = rotaPost(async (env, c) => {
  const data = dataDeRegistro(c.data);
  const chave = chaveEnvio(c.chave_envio);
  const pesoG = Math.round(numero(c.kg, 25, 350, "peso_invalido") * 100) * 10;
  if (!(await jaEnviado(env, "pesos", chave))) await gravarPeso(env, data, pesoG, chave);
});
