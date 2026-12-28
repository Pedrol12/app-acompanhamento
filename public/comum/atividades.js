// Atividades e seus METs. Fonte única para o gasto do treino.
export const MET_MUSCULACAO = 3.5;
export const CARDIOS = [
  ["caminhada-esteira", "Esteira caminhando", 3.5], ["corrida-esteira", "Esteira correndo", 9], ["corrida-rua", "Corrida na rua", 9],
  ["bicicleta", "Bicicleta ergométrica", 7], ["eliptico", "Elíptico", 5], ["escada", "Escada", 9], ["natacao", "Natação", 6],
  ["futebol", "Futebol", 7], ["boxe", "Boxe no saco", 5.5], ["corda", "Pular corda", 11],
].map(([id, nome, met]) => ({ id, nome, met }));
// Para atividade que não está na lista.
export const INTENSIDADES = [["leve", "Leve", 3], ["moderada", "Moderada", 5], ["forte", "Forte", 8]].map(([id, nome, met]) => ({ id, nome, met }));
