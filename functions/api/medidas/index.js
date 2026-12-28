// GET /api/medidas lista; POST { data, cintura, braco, peito, coxa } (cm) grava o dia, completando o que já houver.
import { rotaGet, rotaPost, dataDeRegistro, numero, opcional, recusar } from "../../_lib/validacao.js";
import { medidasDoPlano } from "../../../public/comum/medidas.js";

const colunasDoPlano = () => medidasDoPlano().map((m) => m.id + "_mm");

export const onRequestGet = rotaGet(async (env) => ({
  medidas: (await env.DB.prepare("SELECT id, data, " + colunasDoPlano().join(", ") + " FROM medidas WHERE cancelado_em IS NULL ORDER BY data").all()).results,
}));

export const onRequestPost = rotaPost(async (env, c) => {
  const data = dataDeRegistro(c.data);
  const valores = medidasDoPlano().map((m) => opcional(c[m.id], (v) => Math.round(numero(v, m.minimo, m.maximo, m.id + "_invalida") * 10)));
  if (valores.every((v) => v === null)) recusar("sem_medida");
  const colunas = colunasDoPlano();
  // Um comando só: campo vazio mantém o que já estava naquele dia. Reenviar não duplica.
  await env.DB
    .prepare("INSERT INTO medidas (data, " + colunas.join(", ") + ", criado_em) VALUES (?" + ", ?".repeat(colunas.length + 1) + ") ON CONFLICT (data) WHERE cancelado_em IS NULL DO UPDATE SET " +
      colunas.map((n) => n + " = COALESCE(excluded." + n + ", " + n + ")").join(", "))
    .bind(data, ...valores, Date.now()).run();
});
