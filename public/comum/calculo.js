// Todo o cálculo de calorias (Mifflin-St Jeor + METs). Só aqui. Sem arredondar: quem arredonda é a tela.
import { MET_MUSCULACAO } from "./atividades.js";
import { plano } from "./plano.js";
import { diasEntre } from "./datas.js";

export const MIN_POR_SERIE = 3; // execução e descanso

// Tempo de musculação: o informado vale; sem ele, estima pelas séries dos exercícios feitos.
export function tempoMusculacao(informado, exercicios) {
  if (informado > 0) return { minutos: informado, estimado: false };
  const minutos = exercicios.reduce((t, e) => t + e.series.length, 0) * MIN_POR_SERIE;
  return { minutos, estimado: minutos > 0 };
}
export const FATORES = [[1.2, "Mais sentado"], [1.3, "Meio a meio"], [1.4, "Mais em pé ou andando"]];

export function idade(nascimento, data) {
  const anos = Number(data.slice(0, 4)) - Number(nascimento.slice(0, 4));
  return data.slice(5) < nascimento.slice(5) ? anos - 1 : anos;
}
export function repouso({ kg, altura_cm, anos, sexo }) {
  return 10 * kg + 6.25 * altura_cm - 5 * anos + (sexo === "homem" ? 5 : -161);
}
export const gastoAtividade = (met, kg, minutos) => (met - 1) * kg * (minutos / 60);
// Estimativa da IA só é aceita entre MET 2 e MET 8 (já sem o repouso).
export const faixaMusculacao = (kg, minutos) => [gastoAtividade(2, kg, minutos), gastoAtividade(8, kg, minutos)];
// Muda se mudarem exercícios, séries ou tempo (a ordem não importa).
export const assinaturaTreino = (minutos, exercicios) =>
  JSON.stringify([minutos, exercicios.map((e) => [e.nome, e.series.map((s) => [s.reps, s.peso_g])]).sort((a, b) => a[0].localeCompare(b[0]))]);

// pesos: [{ data, peso_g }] em ordem de data. Último até o dia; se não houver, o primeiro.
export function pesoDoDia(pesos, data) {
  if (!pesos.length) return null;
  const ate = pesos.filter((p) => p.data <= data);
  return (ate.length ? ate[ate.length - 1] : pesos[0]).peso_g / 1000;
}

// Caiu nos 2 últimos registros seguidos, ou 1 kg ou mais abaixo do maior das 4 semanas até o último registro.
export function pesoCaindo(pesos) {
  if (pesos.length < 2) return false;
  const [a, b, c] = pesos.slice(-3).map((p) => p.peso_g);
  const ultimo = pesos.at(-1);
  const maior = Math.max(...pesos.filter((p) => diasEntre(p.data, ultimo.data) <= 28).map((p) => p.peso_g));
  return (pesos.length >= 3 && b < a && c < b) || maior - ultimo.peso_g >= 1000;
}
export function oQueFalta(perfil, pesos) {
  const falta = [];
  if (!perfil?.altura_cm) falta.push("altura");
  if (!perfil?.nascimento) falta.push("data de nascimento");
  if (!perfil?.sexo) falta.push("sexo");
  if (!pesos.length) falta.push("peso");
  return falta;
}

// Um treino: { treino, exercicios, musculacaoMin (informado), concluido, ia: { kcal, assinatura } ou null }.
function resumoDoTreino(t, kg) {
  const tempo = tempoMusculacao(t.musculacaoMin, t.exercicios);
  const valeIa = Boolean(t.ia && t.concluido && t.ia.assinatura === assinaturaTreino(tempo.minutos, t.exercicios));
  return {
    treino: t.treino, minutos: tempo.minutos, estimado: tempo.estimado, concluido: Boolean(t.concluido),
    musculacaoIa: valeIa, iaVencida: Boolean(t.ia && t.concluido && !valeIa),
    kcal: kg === null ? null : valeIa ? t.ia.kcal : gastoAtividade(MET_MUSCULACAO, kg, tempo.minutos),
  };
}

// registros: comidas e bebidas do dia (proteina null = não informada); cardios: [{ met, minutos }].
export function resumoDoDia({ data, perfil, pesos, registros, cardios, treinos = [], fechado }) {
  const soma = (campo) => registros.reduce((t, r) => t + r[campo], 0);
  const resumo = { comidas: soma("kcal"), proteina: soma("proteina"), falta: oQueFalta(perfil, pesos), gasto: null, deficit: null, completo: Boolean(fechado) };
  resumo.semProteina = registros.filter((r) => r.proteina === null).length;
  const kg = resumo.falta.length ? null : pesoDoDia(pesos, data);
  resumo.treinos = treinos.map((x) => resumoDoTreino(x, kg));
  const soma2 = (campo) => resumo.treinos.reduce((total, x) => total + x[campo], 0);
  resumo.musculacaoMin = soma2("minutos");
  resumo.tempoEstimado = resumo.treinos.some((x) => x.estimado);
  if (resumo.falta.length) return resumo;
  const base = repouso({ kg, altura_cm: perfil.altura_cm, anos: idade(perfil.nascimento, data), sexo: perfil.sexo });
  const treino = cardios.reduce((total, c) => total + gastoAtividade(c.met, kg, c.minutos), soma2("kcal"));
  resumo.gasto = base * (perfil.fator || plano.fatorPadrao) + treino;
  resumo.deficit = resumo.gasto - resumo.comidas;
  if (plano.ganho) {
    // Alvo do dia: o gasto e, abaixo da faixa, um pouco a mais. Nunca menos que o gasto.
    resumo.alvo = resumo.gasto + (kg < plano.ganho.abaixoDeKg ? plano.ganho.kcalAMais : 0);
    resumo.faltam = Math.max(0, Math.round(resumo.alvo) - Math.round(resumo.comidas));
  }
  return resumo;
}
