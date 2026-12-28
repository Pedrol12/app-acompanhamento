// Medidas do corpo: faixas aceitas, como medir, diferença entre a primeira e a última e a mais próxima de uma data.
import { diasEntre } from "./datas.js";
import { plano } from "./plano.js";

const TODAS = [
  ["cintura", "Cintura", 40, 200, "Na altura do umbigo, com a barriga relaxada."],
  ["braco", "Braço", 15, 70, "No meio entre o ombro e o cotovelo, braço solto. Sempre o mesmo braço."],
  ["peito", "Peito", 50, 200, "Na altura dos mamilos, braços soltos, depois de soltar o ar."],
  ["coxa", "Coxa", 25, 110, "No meio entre o quadril e o joelho, em pé. Sempre a mesma perna."],
  ["quadril", "Quadril", 50, 200, "Na parte mais larga do bumbum, pés juntos."],
  ["panturrilha", "Panturrilha", 20, 70, "Na parte mais grossa, em pé. Sempre a mesma perna."],
].map(([id, nome, minimo, maximo, dica]) => ({ id, nome, minimo, maximo, dica }));
export const medidasDoPlano = () => plano.medidas.map((id) => TODAS.find((m) => m.id === id));
export const COMO_MEDIR = "Fita reta, encostada, sem apertar.";

const cm = (mm) => (mm / 10).toLocaleString("pt-BR", { maximumFractionDigits: 1 });
export const textoDaMedida = (m, registro) => (registro[m.id + "_mm"] == null ? null : m.nome + " " + cm(registro[m.id + "_mm"]) + " cm");

// lista em ordem de data. "Cintura: 92 → 87 cm (−5)", sem julgar.
export function comparacoes(lista) {
  return medidasDoPlano().map((m) => {
    const com = lista.filter((r) => r[m.id + "_mm"] != null);
    if (!com.length) return null;
    const a = com[0][m.id + "_mm"], b = com.at(-1)[m.id + "_mm"];
    if (com.length === 1) return m.nome + ": " + cm(a) + " cm";
    const sinal = b > a ? "+" : b < a ? "−" : "";
    return m.nome + ": " + cm(a) + " → " + cm(b) + " cm (" + sinal + cm(Math.abs(b - a)) + ")";
  }).filter(Boolean);
}
// O registro da mesma data ou o mais próximo até "dias" de distância; null se não houver.
export function medidaProxima(lista, data, dias = 7) {
  const perto = lista.map((r) => ({ r, d: Math.abs(diasEntre(r.data, data)) })).filter((x) => x.d <= dias);
  return perto.sort((a, b) => a.d - b.d || a.r.data.localeCompare(b.r.data))[0]?.r ?? null;
}
