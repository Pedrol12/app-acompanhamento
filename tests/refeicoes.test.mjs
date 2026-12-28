// Refeições: prato de qualquer dia, "Outro" com vários itens, trocar não soma, desfazer tira tudo e escolha única.
import test, { before, after } from "node:test";
import assert from "node:assert/strict";
import { iniciarServidor } from "./helpers/servidor.mjs";
import { entrar, chave } from "./helpers/cliente.mjs";
import { pratosDaRefeicao } from "../public/comum/plano.js";
import { hojeBrasil, somarDias, inicioSemana } from "../public/comum/datas.js";

let srv, c;
before(async () => { srv = await iniciarServidor(); c = await entrar(srv); });
after(async () => { await srv?.parar(); });

const segunda = somarDias(inicioSemana(hojeBrasil()), -14);
const no = (n) => somarDias(segunda, n);
const dia = async (data) => (await c.get("/api/dia?data=" + data)).json;
const prato = (data, refeicao, p, extra = {}) => c.post("/api/registros", { data, tipo: "refeicao", refeicao, prato: p, chave_envio: chave(), ...extra });
const item = (nome, kcal, extra = {}) => ({ nome, porcao: "1 prato", kcal, proteina: 10, ...extra });
const outro = (data, refeicao, itens, extra = {}) => c.post("/api/registros/foto", { data, refeicao, itens, origem: "manual", chave_envio: chave(), ...extra });
const nomeDo = (p) => pratosDaRefeicao("almoco").find((x) => x.prato === p).nome;
const ativos = async (data) => (await dia(data)).registros.map((r) => [r.refeicao, r.nome, r.kcal]);

test("prato-de-quinta-na-segunda-grava-a-copia-e-trocar-nao-soma", async () => {
  await prato(segunda, "almoco", "4");
  assert.deepEqual(await ativos(segunda), [["almoco", nomeDo("4"), 520]]);
  await prato(segunda, "almoco", "livre");
  assert.deepEqual(await ativos(segunda), [["almoco", nomeDo("livre"), 550]]);
  assert.equal((await dia(segunda)).resumo.comidas, 550);
});

test("outro-com-varios-itens-vale-como-a-refeicao-troca-e-desfaz-tudo", async () => {
  const data = no(1);
  await prato(data, "almoco", "2");
  await outro(data, "almoco", [item("Lasanha", 700), item("Coca", 140, { bebida: true })]);
  assert.deepEqual(await ativos(data), [["almoco#0", "Lasanha", 700], ["almoco#1", "Coca", 140]]);
  assert.equal((await dia(data)).resumo.comidas, 840);
  assert.equal((await c.post("/api/dia", { data, fechado: true })).status, 200);
  await outro(data, "almoco", [item("Sanduíche", 400)]);
  assert.deepEqual(await ativos(data), [["almoco#0", "Sanduíche", 400]]);
  assert.equal((await dia(data)).fechado, false, "lançar reabre o dia fechado");
  await outro(data, "almoco", [item("A", 100), item("B", 200)]);
  await c.post("/api/registros/cancelar", { id: (await dia(data)).registros[1].id });
  assert.deepEqual(await ativos(data), []);
});

test("prato-que-nao-existe-na-refeicao-e-recusado-sem-apagar-a-escolha", async () => {
  const data = no(2);
  await prato(data, "almoco", "1");
  for (const [r, p] of [["almoco", "9"], ["lanche", "livre"], ["antes", "1"], ["depois", "C"], ["ceia", "1"]]) {
    assert.equal((await prato(data, r, p)).json.error, "refeicao_invalida", r + " " + p);
  }
  assert.equal((await outro(data, "ceia", [item("X", 1)])).json.error, "refeicao_invalida");
  assert.equal((await c.post("/api/registros/foto", { data, itens: [item("X", 1)], origem: "manual", chave_envio: chave() })).json.error, "tipo_invalido");
  assert.equal((await ativos(data)).length, 1);
  assert.equal(pratosDaRefeicao("almoco").length, 6);
});

test("uma-escolha-por-refeicao-com-pedidos-simultaneos-e-toque-duplo", async () => {
  const data = no(3), envio = chave();
  const r = await Promise.all([
    prato(data, "lanche", "1"), prato(data, "lanche", "2"), prato(data, "lanche", "3"),
    outro(data, "marmita", [item("A", 100), item("B", 100)], { chave_envio: envio }),
    outro(data, "marmita", [item("A", 100), item("B", 100)], { chave_envio: envio }),
    prato(data, "marmita", "1"),
  ]);
  assert.ok(r.every((x) => x.status === 200), JSON.stringify(r.map((x) => x.json)));
  const lista = (await dia(data)).registros.map((x) => x.refeicao);
  assert.equal(lista.filter((x) => x === "lanche").length, 1);
  const marmita = lista.filter((x) => x.startsWith("marmita")).sort().join();
  assert.ok(marmita === "marmita" || marmita === "marmita#0,marmita#1", marmita);
});

test("sabado-e-domingo-aceitam-as-tres-refeicoes-com-qualquer-prato", async () => {
  for (const data of [no(5), no(6)]) {
    for (const [r, p] of [["almoco", "1"], ["lanche", "4"], ["marmita", "5"]]) assert.equal((await prato(data, r, p)).status, 200);
    assert.equal((await dia(data)).registros.length, 3);
  }
  assert.equal((await outro(no(5), "almoco", [item("Fora de casa", 900)])).status, 200);
  assert.equal((await dia(no(5))).registros.length, 3);
});

test("refeicao-livre-de-outro-dia-recusa-o-outro-livre-sem-apagar-a-escolha", async () => {
  assert.equal((await outro(no(8), "almoco", [item("Pizza", 900)], { livre: true })).status, 200);
  await prato(no(9), "almoco", "1");
  assert.equal((await outro(no(9), "almoco", [item("Lanche", 900)], { livre: true })).json.error, "livre_usada");
  assert.deepEqual((await ativos(no(9))).map((x) => x[0]), ["almoco"]);
});
