// Início do desafio escolhido no perfil: pode ser no futuro; antes dele não se anota nem conta.
import test, { before, after } from "node:test";
import assert from "node:assert/strict";
import { iniciarServidor } from "./helpers/servidor.mjs";
import { entrar } from "./helpers/cliente.mjs";
import { hojeBrasil, somarDias, daquiAUmAno } from "../public/comum/datas.js";

let srv, c;
before(async () => { srv = await iniciarServidor(); c = await entrar(srv); });
after(async () => { await srv?.parar(); });

const hoje = hojeBrasil();
const perfil = (extra) => c.post("/api/perfil", { altura_cm: 175, ...extra });
const desafio = async (data = hoje) => (await c.get("/api/dia?data=" + data)).json.desafio;
const anotar = (data, extra = { exercicio: "flexao", status: "tudo" }) => c.post("/api/desafio", { data, ...extra });
const tudo = async (data) => { await anotar(data); await anotar(data, { exercicio: "abdominal", status: "tudo" }); };

test("inicio-do-desafio-aceita-data-futura", async () => {
  const futuro = somarDias(hoje, 30);
  assert.equal((await perfil({ desafio_inicio: futuro })).status, 200);
  const d = await desafio();
  assert.deepEqual([d.inicio, d.antes, d.meta, d.sequencia], [futuro, true, 10, 0]);
});

test("anotacao-antes-do-inicio-e-recusada-e-nao-muda-o-inicio", async () => {
  for (const extra of [undefined, { dor: true }]) assert.equal((await anotar(hoje, extra)).json.error, "desafio_nao_comecou");
  assert.equal((await desafio()).inicio, somarDias(hoje, 30));
  assert.equal(srv.sql("SELECT COUNT(*) AS n FROM desafio")[0].n, 0);
});

test("inicio-alem-de-1-ano-e-nascimento-futuro-recusados-sem-salvar-nada", async () => {
  const antes = srv.sql("SELECT * FROM perfil")[0];
  assert.equal((await perfil({ altura_cm: 190, desafio_inicio: somarDias(daquiAUmAno(hoje), 1) })).json.error, "inicio_invalido");
  assert.equal((await perfil({ altura_cm: 190, nascimento: somarDias(hoje, 1) })).json.error, "nascimento_invalido");
  assert.deepEqual(srv.sql("SELECT * FROM perfil")[0], antes);
  assert.equal((await perfil({ desafio_inicio: daquiAUmAno(hoje) })).status, 200);
});

test("meta-e-dias-seguidos-contam-a-partir-do-inicio", async () => {
  // Anotações de antes da data escolhida ficam guardadas, fora da contagem.
  await perfil({ desafio_inicio: somarDias(hoje, -20) });
  for (const n of [-9, -8]) await tudo(somarDias(hoje, n));
  await anotar(somarDias(hoje, -9), { dor: true });
  const inicio = somarDias(hoje, -7);
  await perfil({ desafio_inicio: inicio });
  for (let n = -7; n <= 0; n++) await tudo(somarDias(hoje, n));
  assert.equal((await desafio(somarDias(inicio, -1))).antes, true);
  assert.equal((await desafio(inicio)).meta, 10);
  assert.equal((await desafio(somarDias(inicio, 6))).meta, 10);
  assert.equal((await desafio()).meta, 11);
  assert.equal((await desafio()).sequencia, 8);
  assert.equal(srv.sql("SELECT COUNT(*) AS n FROM desafio")[0].n, 10);
});
