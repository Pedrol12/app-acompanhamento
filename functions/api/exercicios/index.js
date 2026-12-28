// POST /api/exercicios: marca um exercício do dia com a lista de séries (reps e peso opcionais). Regravar substitui,
// menos pelo "Adicionar exercício" (novo), que nunca apaga o que já foi anotado.
import { rotaPost, dataDeRegistro, chaveEnvio, inteiro, numero, opcional, nomeLimpo, recusar } from "../../_lib/validacao.js";
import { jaEnviado } from "../../_lib/banco.js";
import { treinoDoPedido } from "../../_lib/treino.js";
import { chaveDoNome } from "../../_lib/comida.js";
import { TREINOS } from "../../../public/comum/plano.js";
import { MAX_SERIES } from "../../../public/comum/series.js";

function conferirSeries(lista) {
  if (!Array.isArray(lista) || !lista.length || lista.length > MAX_SERIES) recusar("series_invalidas");
  return lista.map((s) => ({
    reps: opcional(s?.reps, (v) => inteiro(v, 1, 1000, "reps_invalidas")),
    peso_g: opcional(s?.peso_kg, (v) => Math.round(numero(v, 0, 1000, "carga_invalida") * 100) * 10),
  }));
}

export const onRequestPost = rotaPost(async (env, c) => {
  const data = dataDeRegistro(c.data);
  const chave = chaveEnvio(c.chave_envio);
  let nome = nomeLimpo(c.nome);
  const series = conferirSeries(c.series);
  const treino = treinoDoPedido(c.treino, data);
  if (await jaEnviado(env, "exercicios", chave)) return;
  if (c.novo === true) {
    const igual = (n) => chaveDoNome(n) === chaveDoNome(nome);
    const marcados = (await env.DB.prepare("SELECT nome FROM exercicios WHERE data = ? AND treino = ? AND cancelado_em IS NULL").bind(data, treino).all()).results;
    if (marcados.some((m) => igual(m.nome))) recusar("exercicio_ja_marcado", 409);
    nome = TREINOS.flatMap((t) => t.exercicios).find((e) => igual(e.nome))?.nome ?? nome; // usa o nome do plano
  }
  const agora = Date.now();
  await env.DB.batch([
    env.DB.prepare("UPDATE exercicios SET cancelado_em = ? WHERE data = ? AND treino = ? AND nome = ? AND cancelado_em IS NULL AND chave_envio <> ?").bind(agora, data, treino, nome, chave),
    env.DB.prepare("INSERT INTO exercicios (data, treino, nome, criado_em, chave_envio) VALUES (?, ?, ?, ?, ?) ON CONFLICT DO NOTHING").bind(data, treino, nome, agora, chave),
    ...series.map((s, i) => env.DB
      .prepare("INSERT INTO exercicio_series (exercicio_id, ordem, reps, peso_g) SELECT id, ?, ?, ? FROM exercicios WHERE chave_envio = ? ON CONFLICT DO NOTHING")
      .bind(i + 1, s.reps, s.peso_g, chave)),
  ]);
});
