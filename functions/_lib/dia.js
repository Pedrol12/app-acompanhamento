// Junta tudo de um dia para a tela (registros, treino, desafio, refeição livre e o resumo calculado).
import { perfilAtual, pesosAtivos, inicioDoDesafio } from "./banco.js";
import { exerciciosDoDia, ultimosPesos } from "./treino.js";
import { linhasDosTreinos, juntarTreinos } from "./treinos-dia.js";
import { metaDoDia, sequencia } from "./desafio.js";
import { resumoDoDia, pesoDoDia, pesoCaindo } from "../../public/comum/calculo.js";
import { hojeBrasil, inicioSemana } from "../../public/comum/datas.js";
import { CARDIOS } from "../../public/comum/atividades.js";
import { plano } from "../../public/comum/plano.js";

async function ultimaMedida(env) {
  try {
    return (await env.DB.prepare("SELECT MAX(data) AS data FROM medidas WHERE cancelado_em IS NULL").first()).data;
  } catch {
    return null; // banco ainda sem a migração 0004
  }
}
async function desafioDoDia(env, data) {
  const [{ results: linhas }, definido] = await Promise.all([
    env.DB.prepare("SELECT data, flexao, flexao_qtd, abdominal, abdominal_qtd, dor FROM desafio ORDER BY data").all(),
    inicioDoDesafio(env),
  ]);
  const inicio = definido || data; // sem anotação nem escolha, a meta é a inicial
  const contam = definido ? linhas.filter((l) => l.data >= definido) : linhas; // o que veio antes fica guardado, sem contar
  const doDia = linhas.find((l) => l.data === data) || { flexao: null, flexao_qtd: null, abdominal: null, abdominal_qtd: null, dor: 0 };
  const comDor = contam.filter((l) => l.dor).map((l) => l.data);
  const metas = Object.fromEntries(plano.desafio.exercicios.map((e) => [e.coluna, metaDoDia(inicio, data, comDor, e)]));
  return { ...doDia, inicio, antes: data < inicio, metas, meta: metas.flexao, sequencia: sequencia(contam, hojeBrasil()) };
}

// Quem está ganhando massa não tem meta fixa de calorias (o alvo sai do gasto); a proteína sugerida vem do peso.
function metasDe(perfil, kg) {
  const sugerida = plano.ganho && kg !== null ? Math.round(kg * plano.ganho.proteinaPorKg) : null;
  return { kcal: plano.ganho ? null : perfil?.meta_kcal ?? null, proteina: perfil?.meta_proteina ?? sugerida };
}
// As consultas vão todas juntas: em fila, cada uma soma uma ida e volta ao banco e a tela leva segundos.
// tela ("hoje" ou "treino") deixa de fora o que aquela tela não mostra; sem ela, vem tudo.
export async function montarDia(env, data, tela = null) {
  const hoje = tela !== "treino", treino = tela !== "hoje";
  const lista = async (sql, ...v) => (await env.DB.prepare(sql).bind(...v).all()).results;
  const [perfil, pesos, linhas, exercicios, linhasDeTreino, cardios, doDia, livres, usados, meus, ultimasCargas, medida, desafio] = await Promise.all([
    perfilAtual(env),
    pesosAtivos(env),
    // SELECT * em registros e dias: as colunas da 0002 podem ainda não existir no banco.
    lista("SELECT * FROM registros WHERE data = ? AND cancelado_em IS NULL ORDER BY criado_em, id", data),
    exerciciosDoDia(env, data),
    linhasDosTreinos(env, data),
    lista("SELECT id, nome, met, minutos FROM cardios WHERE data = ? AND cancelado_em IS NULL ORDER BY criado_em, id", data),
    env.DB.prepare("SELECT * FROM dias WHERE data = ?").bind(data).first(),
    hoje ? lista("SELECT data, nome FROM registros WHERE semana = ? AND livre = 1 AND cancelado_em IS NULL ORDER BY criado_em, id", inicioSemana(data)) : [],
    // Cardios com nome próprio já usados, para escolher de novo (o mais recente vale).
    treino ? lista("SELECT nome, met FROM cardios WHERE cancelado_em IS NULL ORDER BY criado_em, id") : [],
    hoje ? lista("SELECT id, nome, kcal, proteina FROM alimentos_meus WHERE cancelado_em IS NULL ORDER BY nome_chave") : [],
    treino ? ultimosPesos(env, data) : null,
    hoje ? ultimaMedida(env) : null,
    hoje ? desafioDoDia(env, data) : null,
  ]);
  const registros = linhas
    .map(({ id, tipo, refeicao, nome, detalhe, kcal, proteina, livre, origem = null }) => ({ id, tipo, refeicao, nome, detalhe, kcal, proteina, livre, origem }));
  const marcas = doDia || { fechado: 0, so_agua: 0 };
  const livre = livres.length ? { data: livres[0].data, nomes: livres.map((l) => l.nome) } : null;
  const cardiosMeus = [...new Map(usados.filter((c) => !CARDIOS.some((a) => a.nome === c.nome)).map((c) => [c.nome, c])).values()];
  return {
    data, hoje: hojeBrasil(), temPerfil: Boolean(perfil),
    metas: metasDe(perfil, pesoDoDia(pesos, data)),
    lembreteLigado: !plano.opcionais || perfil?.lembrete_mensal === 1,
    avisoPeso: Boolean(plano.ganho) && pesoCaindo(pesos),
    registros, exercicios, cardios,
    ...(treino && { cardiosMeus, ultimasCargas }),
    fechado: Boolean(marcas.fechado), soAgua: Boolean(marcas.so_agua),
    ...(hoje && { meus, livre, ultimaMedida: medida, desafio: { ...desafio, ligado: !plano.opcionais || perfil?.desafio_ligado !== 0 } }),
    resumo: resumoDoDia({ data, perfil, pesos, registros, cardios, treinos: juntarTreinos(linhasDeTreino, exercicios), fechado: marcas.fechado }),
  };
}
