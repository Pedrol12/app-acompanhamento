// Plano de exemplo, com valores inventados. É o mesmo de android/app/src/main/assets/plano.json.
// kcal e proteína (g) são estimativas. Dias: 0 = domingo ... 6 = sábado.
const r = (nome, kcal, proteina) => ({ nome, kcal, proteina });
const ex = (nome, series) => ({ nome, series });
const daSemana = (lista) => lista.map((p, i) => ({ prato: String(i + 1), dia: i + 1, ...p }));

export const EXEMPLO = {
  fatorPadrao: 1.2,
  refeicoes: [["antes", "Café da manhã"], ["depois", "Lanche da manhã"], ["almoco", "Almoço"], ["lanche", "Lanche da tarde"], ["marmita", "Jantar"]],
  pratos: {
    antes: [{ prato: "", ...r("Fruta", 80, 1) }],
    depois: [{ prato: "A", ...r("Iogurte com granola", 250, 12) }, { prato: "B", ...r("Sanduíche de queijo", 300, 15) }],
    almoco: [
      ...daSemana([
        r("Prato de exemplo 1: arroz, feijão e frango", 550, 40), r("Prato de exemplo 2: massa com legumes", 500, 20),
        r("Prato de exemplo 3: peixe com purê", 480, 35), r("Prato de exemplo 4: carne com salada", 520, 38),
        r("Prato de exemplo 5: omelete com arroz", 450, 25),
      ]),
      { prato: "livre", dia: 0, ...r("Prato de exemplo de domingo", 550, 35) },
    ],
    lanche: daSemana([r("Vitamina de banana", 220, 9), r("Torrada com ovo", 210, 12), r("Iogurte natural", 150, 8), r("Mix de castanhas", 180, 5), r("Queijo com fruta", 190, 10)]),
    marmita: daSemana([r("Sopa de legumes", 300, 12), r("Wrap de frango", 400, 30), r("Risoto simples", 450, 18), r("Salada completa", 350, 22), r("Panqueca salgada", 420, 24)]),
  },
  treinos: [
    { id: "peito", nome: "Peito", exercicios: [ex("Supino máquina", "3x10"), ex("Flexão inclinada", "3x12"), ex("Prancha", "3 séries")] },
    { id: "costas", nome: "Costas", exercicios: [ex("Puxada frente", "3x10"), ex("Remada baixa", "3x10")] },
    { id: "perna", nome: "Perna", exercicios: [ex("Agachamento", "3x10"), ex("Panturrilha", "3x15"), ex("Prancha", "3 séries")] },
    { id: "cardio", nome: "Cardio", exercicios: [] },
  ],
  sugestao: { 1: "peito", 2: "costas", 3: "cardio", 4: "perna", 5: "cardio" },
  medidas: ["cintura", "braco", "peito", "coxa"],
  opcionais: false, // true deixa ligar e desligar o desafio e o lembrete no perfil
  desafio: {
    // "coluna" é o lugar onde fica guardado na tabela desafio.
    exercicios: [
      { id: "flexao", coluna: "flexao", nome: "Flexões", inicial: 10, passo: 1, maximo: null },
      { id: "abdominal", coluna: "abdominal", nome: "Abdominais", inicial: 10, passo: 1, maximo: null },
    ],
  },
};
