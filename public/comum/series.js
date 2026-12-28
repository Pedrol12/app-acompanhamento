// Séries da musculação: o que o plano pede e como escrever o que foi feito. Fonte única (navegador e servidor).
export const MAX_SERIES = 30;

// "3x10" vira 3 séries de 10; "3 séries" vira 3 séries sem repetições.
export function seriesDoPlano(texto) {
  const [, n, reps] = /^(\d+)(?:x(\d+))?/.exec(texto || "") || [];
  return Array.from({ length: Number(n) || 1 }, () => ({ reps: reps ? Number(reps) : null, peso_g: null }));
}
const kg = (g) => (g / 1000).toLocaleString("pt-BR", { maximumFractionDigits: 2, useGrouping: false });
// [{ reps, peso_g }] vira "2x12 com 20 kg, 2x12 com 25 kg" (junta as seguidas iguais).
export function resumoSeries(series) {
  const grupos = [];
  for (const s of series) {
    const g = grupos.at(-1);
    if (g && g.reps === s.reps && g.peso_g === s.peso_g) g.n++;
    else grupos.push({ n: 1, reps: s.reps, peso_g: s.peso_g });
  }
  return grupos.map((g) => (g.reps ? g.n + "x" + g.reps : g.n + (g.n > 1 ? " séries" : " série")) + (g.peso_g === null ? "" : " com " + kg(g.peso_g) + " kg")).join(", ");
}
