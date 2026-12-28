// Uma escolha ativa por refeição por dia. Gravar substitui a anterior (que fica cancelada), num lote só do banco.
// Na coluna "refeicao": "almoco" é um prato do plano; "almoco#0", "almoco#1"... são os itens de "Outro".
import { recusar } from "./validacao.js";
import { jaEnviado, reabrirDia } from "./banco.js";
import { inicioSemana } from "../../public/comum/datas.js";

const CHAVE = "(chave_envio = ? OR (chave_envio >= ? AND chave_envio < ?))";
const LIVRE = "(? = 0 OR NOT EXISTS (SELECT 1 FROM registros WHERE semana = ? AND livre = 1 AND cancelado_em IS NULL AND data <> ?))";

// Os itens de um envio têm as chaves "<chave>:0", "<chave>:1"... (o prato do plano usa a própria chave).
export async function envioJaGravado(env, chave) {
  if (await jaEnviado(env, "registros", chave)) return true;
  const r = await env.DB.prepare("SELECT COUNT(*) AS total, SUM(cancelado_em IS NULL) AS ativos FROM registros WHERE chave_envio >= ? AND chave_envio < ?")
    .bind(chave + ":", chave + ";").first();
  if (r.total && !r.ativos) recusar("envio_cancelado", 409);
  return r.total > 0;
}

// itens: [{ nome, detalhe, kcal, proteina, chave, refeicao }]. refeicao é a base (ex.: "almoco") quando substitui uma refeição.
export async function gravarItens(env, { data, tipo, refeicao, itens, livre, origem = null, chave }) {
  const semana = inicioSemana(data), agora = Date.now(), marca = [livre, semana, data];
  const comOrigem = origem ? ", origem" : "", valorOrigem = origem ? ", ?" : ""; // sem origem, vale em banco sem a 0002
  const comandos = itens.map((i) => env.DB
    .prepare("INSERT INTO registros (data, semana, tipo, refeicao, nome, detalhe, kcal, proteina, livre, criado_em, chave_envio" + comOrigem + ") SELECT ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?" + valorOrigem +
      " WHERE " + LIVRE + " ON CONFLICT DO NOTHING")
    .bind(data, semana, tipo, i.refeicao ?? null, i.nome, i.detalhe, i.kcal, i.proteina, livre, agora, i.chave, ...(origem ? [origem] : []), ...marca));
  // Tocar de novo no mesmo prato do plano não mexe em nada.
  const prato = refeicao && itens[0].refeicao === refeicao ? itens[0] : null;
  const MESMO = "SELECT 1 FROM registros WHERE data = ? AND refeicao = ? AND nome = ? AND cancelado_em IS NULL";
  if (refeicao) {
    comandos.unshift(env.DB
      .prepare("UPDATE registros SET cancelado_em = ? WHERE data = ? AND cancelado_em IS NULL AND (refeicao = ? OR (refeicao >= ? AND refeicao < ?)) AND NOT EXISTS (SELECT 1 FROM registros WHERE " + CHAVE + ") AND " + LIVRE + (prato ? " AND NOT EXISTS (" + MESMO + ")" : ""))
      .bind(agora, data, refeicao, refeicao + "#", refeicao + "$", chave, chave + ":", chave + ";", ...marca, ...(prato ? [data, refeicao, prato.nome] : [])));
  }
  const feitos = await env.DB.batch(comandos);
  if (!feitos.slice(refeicao ? 1 : 0).some((g) => g.meta.changes)) {
    if (await envioJaGravado(env, chave)) return {};
    if (prato && (await env.DB.prepare(MESMO).bind(data, refeicao, prato.nome).first())) return {};
    const outra = await env.DB.prepare("SELECT data FROM registros WHERE semana = ? AND livre = 1 AND cancelado_em IS NULL AND data <> ?").bind(semana, data).first();
    recusar("livre_usada", 409, { dia: outra?.data });
  }
  return { reabriu: await reabrirDia(env, data) };
}
