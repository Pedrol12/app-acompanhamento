// Bebidas com kcal (e proteína, só no leite) aproximadas por 100 ml e os atalhos de tamanho. Fonte única.
export const BEBIDAS = [
  ["agua", "Água", 0], ["cafe", "Café sem açúcar", 2], ["cafe-acucar", "Café com açúcar", 30],
  ["refrigerante", "Refrigerante", 42], ["refrigerante-zero", "Refrigerante zero", 0], ["suco-laranja", "Suco de laranja", 45],
  ["leite", "Leite integral", 60, 3.2], ["agua-coco", "Água de coco", 20], ["energetico", "Energético", 45],
  ["cerveja", "Cerveja", 43], ["vinho", "Vinho", 83], ["caipirinha", "Caipirinha", 150], ["destilado", "Destilado", 231],
].map(([id, nome, kcal100, proteina100 = 0]) => ({ id, nome, kcal100, proteina100 }));

export const TAMANHOS = [["Copo", 200], ["Lata", 350], ["Garrafa", 600]].map(([nome, ml]) => ({ nome, ml }));

// Bebida com calorias lançada pela IA ("Outro" ou "Dizer o que comi"): fica marcada no detalhe, sem mudar o banco.
export const MARCA_BEBIDA = "bebida com calorias";
// Garantia contra a IA: iogurte, shake e afins, ou 5 g ou mais de proteína, são comida.
const E_COMIDA = /\b(iogurte|vitamina|milk ?shake|shake|whey|sopa|leite com aveia)/i;
export const bebidaQueNaoAlimenta = (nome, proteina) => !E_COMIDA.test(nome) && !(proteina >= 5);
export const ehSoBebida = (r) => r.tipo === "bebida" || (r.detalhe || "").split(" · ").includes(MARCA_BEBIDA);
