// API com banco isolado: acesso, refeição livre, toque duplo, data futura, bebidas, dia incompleto e desafio.
import test, { before, after } from "node:test";
import assert from "node:assert/strict";
import { iniciarServidor } from "./helpers/servidor.mjs";
import { Cliente, entrar, chave } from "./helpers/cliente.mjs";
import { hojeBrasil, somarDias, inicioSemana } from "../public/comum/datas.js";

let srv, c;
before(async () => { srv = await iniciarServidor(); c = await entrar(srv); });
after(async () => { await srv?.parar(); });

const hoje = hojeBrasil();
const segunda = somarDias(inicioSemana(hoje), -14); // uma semana inteira no passado
const dia = async (data) => (await c.get("/api/dia?data=" + data)).json;
const comida = (data, extra) => c.post("/api/registros", { data, chave_envio: chave(), tipo: "alimento", alimento: "pizza", quantidade: 1, ...extra });

test("sem login, nada de /api passa", async () => {
  const fora = new Cliente(srv.url, "203.0.113.9");
  for (const rota of ["/api/dia", "/api/perfil", "/api/pesos", "/api/treino/historico"]) assert.equal((await fora.get(rota)).status, 401, rota);
  for (const rota of ["/api/registros", "/api/desafio", "/api/pesos/cancelar"]) assert.equal((await fora.post(rota, {})).status, 401, rota);
  assert.equal((await fora.post("/api/conta/entrar", { senha: "errada" })).status, 401);
});

test("perfil incompleto diz o que falta; completo calcula", async () => {
  assert.equal((await dia(hoje)).resumo.gasto, null);
  assert.equal((await c.post("/api/perfil", { altura_cm: 175, nascimento: "1999-05-10", sexo: "homem", kg: 80, fator: 1.2 })).status, 200);
  const d = await dia(hoje);
  assert.ok(d.resumo.gasto > 2000);
  assert.deepEqual(d.metas, { kcal: null, proteina: null });
});

test("refeição livre: 1 por semana, de segunda a domingo", async () => {
  assert.equal((await comida(segunda, { livre: true })).status, 200);
  const outra = await comida(somarDias(segunda, 6), { livre: true });
  assert.equal(outra.status, 409);
  assert.deepEqual(outra.json, { error: "livre_usada", dia: segunda });
  assert.equal((await comida(somarDias(segunda, 7), { livre: true })).status, 200);
  assert.equal((await dia(somarDias(segunda, 6))).livre.data, segunda);
  const [a, b] = await Promise.all([1, 2].map((n) => comida(somarDias(segunda, -7 + n), { livre: true })));
  assert.deepEqual([a.status, b.status].sort(), [200, 409]);
});

test("toque duplo não duplica", async () => {
  const data = somarDias(segunda, 1);
  const envio = { data, tipo: "refeicao", refeicao: "almoco", opcao: "", chave_envio: chave() };
  const r = await Promise.all([c.post("/api/registros", envio), c.post("/api/registros", envio), c.post("/api/registros", { ...envio, chave_envio: chave() })]);
  assert.deepEqual(r.map((x) => x.status), [200, 200, 200]);
  const d = await dia(data);
  assert.equal(d.registros.length, 1);
  assert.equal(d.registros[0].kcal, 500); // terça: copiado do plano pelo servidor
  assert.equal((await c.post("/api/registros/cancelar", { id: d.registros[0].id })).status, 200);
  assert.equal((await dia(data)).registros.length, 0);
  assert.equal(srv.sql("SELECT COUNT(*) AS n FROM registros WHERE data = ? AND cancelado_em IS NOT NULL", data)[0].n, 1);
});

test("data futura é recusada em todas as gravações", async () => {
  const data = somarDias(hoje, 1);
  const envios = [
    ["/api/registros", { data, tipo: "alimento", alimento: "pizza", quantidade: 1 }], ["/api/pesos", { data, kg: 80 }],
    ["/api/cardios", { data, atividade: "natacao", minutos: 30 }], ["/api/exercicios", { data, nome: "Supino" }],
    ["/api/desafio", { data, dor: true }], ["/api/dia", { data, fechado: true }],
  ];
  for (const [rota, corpo] of envios) assert.equal((await c.post(rota, { ...corpo, chave_envio: chave() })).json.error, "data_futura", rota);
});

test("bebidas: kcal por ml, outra bebida e só água", async () => {
  const data = somarDias(segunda, 2);
  const beber = (extra) => c.post("/api/registros", { data, tipo: "bebida", chave_envio: chave(), ...extra });
  assert.equal((await c.post("/api/dia", { data, so_agua: true })).status, 200);
  await beber({ bebida: "agua", ml: 600 });
  assert.equal((await dia(data)).soAgua, true);
  await beber({ bebida: "cerveja", ml: 350 });
  await beber({ bebida: "outra", nome: "Vitamina", ml: 300, kcal: 210 });
  const d = await dia(data);
  assert.equal(d.soAgua, false);
  assert.equal(d.resumo.comidas, 150.5 + 210);
  assert.equal((await c.post("/api/dia", { data, so_agua: true })).json.error, "ja_tem_bebida");
});

test("alimento novo fica salvo; o registro guarda a cópia", async () => {
  const data = somarDias(segunda, 3);
  await c.post("/api/registros", { data, tipo: "alimento", quantidade: 2, novo: { nome: "Torta caseira", kcal: 300 }, chave_envio: chave() });
  let d = await dia(data);
  assert.equal(d.registros[0].kcal, 600);
  const meu = d.meus.find((m) => m.nome === "Torta caseira");
  await c.post("/api/registros", { data, tipo: "alimento", quantidade: 1, meu: meu.id, chave_envio: chave() });
  srv.sql("UPDATE alimentos_meus SET kcal = 999 WHERE id = ?", meu.id);
  d = await dia(data);
  assert.equal(d.resumo.comidas, 900);
});

test("dia incompleto até tocar em Fechei o dia", async () => {
  const data = somarDias(segunda, 4);
  assert.equal((await dia(data)).resumo.completo, false);
  await comida(data);
  await c.post("/api/dia", { data, fechado: true });
  assert.equal((await dia(data)).resumo.completo, true);
});

test("treino e cardio entram no gasto; desafio não", async () => {
  const data = somarDias(segunda, 5);
  const antes = (await dia(data)).resumo.gasto;
  await c.post("/api/desafio", { data, exercicio: "flexao", status: "tudo" });
  assert.equal((await dia(data)).resumo.gasto, antes);
  await c.post("/api/dia", { data, concluir_treino: true, musculacao_min: 60 });
  await c.post("/api/cardios", { data, atividade: "outra", nome: "Vôlei", intensidade: "moderada", minutos: 30, chave_envio: chave() });
  assert.equal(Math.round((await dia(data)).resumo.gasto - antes), 2.5 * 80 + 4 * 80 * 0.5);
  await c.post("/api/exercicios", { data, nome: "Supino máquina", series: [{ reps: 10, peso_kg: 40 }], chave_envio: chave() });
  await c.post("/api/exercicios", { data, nome: "Supino máquina", series: [{ reps: 10, peso_kg: 42.5 }], chave_envio: chave() });
  const d = await dia(somarDias(data, 1));
  assert.deepEqual(d.ultimasCargas["Supino máquina"].series, [{ reps: 10, peso_g: 42500 }]);
  assert.equal((await dia(data)).exercicios.length, 1);
});

test("desafio: parte precisa ser menor que a meta; peso do mesmo dia é substituído", async () => {
  const { meta } = (await dia(hoje)).desafio;
  assert.equal((await c.post("/api/desafio", { data: hoje, exercicio: "abdominal", status: "parte", quantidade: meta })).json.error, "parte_invalida");
  assert.equal((await c.post("/api/desafio", { data: hoje, exercicio: "abdominal", status: "parte", quantidade: 6 })).status, 200);
  await c.post("/api/pesos", { data: hoje, kg: 79.4, chave_envio: chave() });
  assert.deepEqual((await c.get("/api/pesos")).json.pesos.map((p) => p.peso_g), [79400]);
});
