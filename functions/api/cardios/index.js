// POST /api/cardios: atividade da lista (atividade) ou própria (nome + intensidade), com os minutos.
import { rotaPost, dataDeRegistro, chaveEnvio, inteiro, nomeLimpo, recusar } from "../../_lib/validacao.js";
import { jaEnviado } from "../../_lib/banco.js";
import { CARDIOS, INTENSIDADES } from "../../../public/comum/atividades.js";

export const onRequestPost = rotaPost(async (env, c) => {
  const data = dataDeRegistro(c.data);
  const chave = chaveEnvio(c.chave_envio);
  const minutos = inteiro(c.minutos, 1, 600, "minutos_invalidos");
  let nome, met;
  if (c.atividade === "outra") {
    nome = nomeLimpo(c.nome);
    met = INTENSIDADES.find((i) => i.id === c.intensidade)?.met;
  } else ({ nome, met } = CARDIOS.find((a) => a.id === c.atividade) || {});
  if (!met) recusar("atividade_invalida");
  if (await jaEnviado(env, "cardios", chave)) return;
  await env.DB.prepare("INSERT INTO cardios (data, nome, met, minutos, criado_em, chave_envio) VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT DO NOTHING")
    .bind(data, nome, met, minutos, Date.now(), chave).run();
});
