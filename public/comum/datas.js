// Datas "AAAA-MM-DD" no fuso de São Paulo. Fonte única, usada pelo navegador e pelo servidor.
const formatador = new Intl.DateTimeFormat("en-CA", { timeZone: "America/Sao_Paulo", year: "numeric", month: "2-digit", day: "2-digit" });
const emUtc = (dia) => new Date(dia + "T00:00:00Z");
const texto = (d) => d.toISOString().slice(0, 10);

export const hojeBrasil = (ms = Date.now()) => formatador.format(new Date(ms));
export function dataValida(s, minimo = "2000-01-01") {
  if (typeof s !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(s) || s < minimo) return false;
  const d = emUtc(s);
  return !isNaN(d) && texto(d) === s;
}
export const somarDias = (dia, n) => texto(new Date(emUtc(dia).getTime() + n * 86400000));
export const diasEntre = (de, ate) => Math.round((emUtc(ate) - emUtc(de)) / 86400000);
export const diaDaSemana = (dia) => emUtc(dia).getUTCDay(); // 0 = domingo
export const inicioSemana = (dia) => somarDias(dia, -((diaDaSemana(dia) + 6) % 7)); // segunda-feira
export const NOMES_DIAS = ["Domingo", "Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado"];
export const daquiAUmAno = (dia) => somarDias(dia, 365);
export const diaMes = (dia) => dia.slice(8, 10) + "/" + dia.slice(5, 7);
