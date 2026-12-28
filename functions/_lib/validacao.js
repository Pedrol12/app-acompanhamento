// Conferências comuns do que chega da tela. Falha vira Recusa (a rota responde o código, sem gravar).
import { erro, json, lerJson } from "./resposta.js";
import { dataValida, hojeBrasil } from "../../public/comum/datas.js";

export class Recusa extends Error {
  constructor(codigo, status = 400, extra = {}) { super(codigo); this.status = status; this.extra = extra; }
}
export const recusar = (codigo, status, extra) => { throw new Recusa(codigo, status, extra); };

function responderRecusa(e) {
  if (!(e instanceof Recusa)) throw e;
  return json({ error: e.message, ...e.extra }, e.status);
}
// Rota POST: lê o JSON, executa e transforma Recusa em resposta.
export const rotaPost = (acao, { limite } = {}) => async ({ request, env }) => {
  const l = await lerJson(request, limite);
  if (l.negado) return l.negado;
  try { return json({ ok: true, ...(await acao(env, l.corpo)) }); } catch (e) { return responderRecusa(e); }
};
export const rotaGet = (acao) => async ({ request, env }) => {
  try { return json(await acao(env, new URL(request.url).searchParams)); } catch (e) { return responderRecusa(e); }
};

// Data de registro: válida e nunca no futuro.
export function dataDeRegistro(data) {
  if (!dataValida(data)) recusar("data_invalida");
  if (data > hojeBrasil()) recusar("data_futura");
  return data;
}
export function numero(v, minimo, maximo, codigo) {
  if (typeof v !== "number" || !Number.isFinite(v) || v < minimo || v > maximo) recusar(codigo);
  return v;
}
export function inteiro(v, minimo, maximo, codigo) {
  if (!Number.isSafeInteger(v)) recusar(codigo);
  return numero(v, minimo, maximo, codigo);
}
export const opcional = (v, conferir) => (v === null || v === undefined || v === "" ? null : conferir(v));
export function nomeLimpo(v) {
  const t = typeof v === "string" ? v.trim().replace(/\s+/g, " ") : "";
  if (!t || t.length > 80) recusar("nome_invalido");
  return t;
}
export function chaveEnvio(v) {
  if (typeof v !== "string" || !/^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/.test(v)) recusar("chave_invalida");
  return v;
}
export { erro };
