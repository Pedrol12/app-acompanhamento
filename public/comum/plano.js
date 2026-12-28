// Plano ativo: cardápio, treinos e desafio. Os dados ficam em plano-exemplo.js; troque por um plano seu.
import { EXEMPLO } from "./plano-exemplo.js";

export const plano = EXEMPLO;
export const TREINOS = plano.treinos;
export const REFEICOES = plano.refeicoes;
// Só aparece se houver registro de fim de semana.
export const TREINO_OUTRO = { id: "outro", nome: "Outros exercícios", exercicios: [] };
export const treinoPorId = (id) => [...TREINOS, TREINO_OUTRO].find((t) => t.id === id);
// Sugestão do dia da semana (null no fim de semana).
export const treinoSugerido = (dia) => plano.sugestao[dia] ?? null;
// Todos os pratos que podem ser escolhidos numa refeição, em qualquer dia: { prato, dia, nome, kcal, proteina }.
export const pratosDaRefeicao = (id) => [...(plano.pratos[id] || [])];
// "almoco#1" (item de "Outro") é da refeição "almoco".
export const refeicaoBase = (valor) => valor?.split("#")[0] ?? null;
