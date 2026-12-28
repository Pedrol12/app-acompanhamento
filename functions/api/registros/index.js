// POST /api/registros: lança refeição do plano, alimento ou bebida. Refeição livre: 1 por semana (segunda a domingo),
// podendo ter vários itens (comida e bebida) do mesmo dia.
import { rotaPost, dataDeRegistro, chaveEnvio, recusar } from "../../_lib/validacao.js";
import { jaEnviado, gravarDia, reabrirDia } from "../../_lib/banco.js";
import { montarRegistro, chaveDoNome } from "../../_lib/comida.js";
import { gravarItens } from "../../_lib/refeicao.js";
import { inicioSemana } from "../../../public/comum/datas.js";

// A semana já tem refeição livre em outro dia?
const livreEmOutroDia = (env, semana, data) => env.DB.prepare("SELECT data FROM registros WHERE semana = ? AND livre = 1 AND cancelado_em IS NULL AND data <> ?").bind(semana, data).first();

export const onRequestPost = rotaPost(async (env, c) => {
  const data = dataDeRegistro(c.data);
  const chave = chaveEnvio(c.chave_envio);
  if (await jaEnviado(env, "registros", chave)) return;
  const r = await montarRegistro(env, c, data);
  // Refeição do plano: substitui a escolha anterior daquela refeição.
  if (c.tipo === "refeicao") {
    return gravarItens(env, { data, tipo: "refeicao", refeicao: r.refeicao, itens: [{ ...r, chave }], livre: 0, chave });
  }
  const semana = inicioSemana(data);
  const livre = c.livre === true ? 1 : 0;
  const g = await env.DB
    .prepare("INSERT INTO registros (data, semana, tipo, refeicao, nome, detalhe, kcal, proteina, livre, criado_em, chave_envio) SELECT ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ? " +
      "WHERE ? = 0 OR NOT EXISTS (SELECT 1 FROM registros WHERE semana = ? AND livre = 1 AND cancelado_em IS NULL AND data <> ?) ON CONFLICT DO NOTHING")
    .bind(data, semana, c.tipo, null, r.nome, r.detalhe, r.kcal, r.proteina, livre, Date.now(), chave, livre, semana, data).run();
  if (!g.meta.changes) {
    if (await jaEnviado(env, "registros", chave)) return; // o mesmo toque chegou duas vezes ao mesmo tempo
    const outra = livre && (await livreEmOutroDia(env, semana, data));
    if (outra) recusar("livre_usada", 409, { dia: outra.data });
    return;
  }
  if (r.salvar) {
    const s = r.salvar;
    await env.DB
      // Só troca um salvo se ele pediu para atualizar ou se o salvo tinha sido apagado.
      .prepare("INSERT INTO alimentos_meus (nome, nome_chave, kcal, proteina, criado_em) VALUES (?, ?, ?, ?, ?) ON CONFLICT (nome_chave) DO UPDATE SET nome = excluded.nome, kcal = excluded.kcal, proteina = excluded.proteina, cancelado_em = NULL WHERE alimentos_meus.cancelado_em IS NOT NULL OR ? = 1")
      .bind(s.nome, chaveDoNome(s.nome), s.kcal, s.proteina, Date.now(), Number(s.atualizar)).run();
  }
  if (r.deixaDeSerSoAgua) await gravarDia(env, data, "so_agua", 0);
  return { reabriu: await reabrirDia(env, data) };
});
