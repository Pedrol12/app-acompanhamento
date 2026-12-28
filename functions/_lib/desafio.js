// Regras do desafio diário: meta que sobe por semana (e congela com dor) e dias seguidos. Funções puras.
import { diasEntre, somarDias } from "../../public/comum/datas.js";

const semanaDe = (inicio, data) => Math.max(0, Math.floor(diasEntre(inicio, data) / 7));

// datasComDor: dias em que apertou "Senti dor". Dor numa semana = a meta não sobe na seguinte.
export function metaDoDia(inicio, data, datasComDor = [], { inicial = 10, passo = 1, maximo = null } = {}) {
  const comDor = new Set(datasComDor.filter((d) => d >= inicio).map((d) => semanaDe(inicio, d)));
  let meta = inicial;
  for (let s = 1; s <= semanaDe(inicio, data); s++) if (!comDor.has(s - 1)) meta += passo;
  return maximo === null ? meta : Math.min(maximo, meta);
}
// linhas: [{ data, flexao, abdominal }]. Hoje ainda sem anotação completa não zera a sequência.
export function sequencia(linhas, hoje) {
  const porData = new Map(linhas.map((l) => [l.data, l]));
  const completo = (d) => porData.get(d)?.flexao === "tudo" && porData.get(d)?.abdominal === "tudo";
  const h = porData.get(hoje);
  const falhouHoje = [h?.flexao, h?.abdominal].some((s) => s === "parte" || s === "nao");
  if (falhouHoje) return 0;
  let dia = completo(hoje) ? hoje : somarDias(hoje, -1);
  let total = 0;
  while (completo(dia)) { total++; dia = somarDias(dia, -1); }
  return total;
}
