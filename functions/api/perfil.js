// GET/POST /api/perfil. Campos vazios ficam vazios (nada de meta inventada). O peso vai para a tabela de pesos.
// kg só chega quando foi mudado na tela.
import { rotaGet, rotaPost, inteiro, numero, opcional, recusar } from "../_lib/validacao.js";
import { perfilAtual, pesosAtivos, gravarPeso, inicioDoDesafio } from "../_lib/banco.js";
import { FATORES } from "../../public/comum/calculo.js";
import { plano } from "../../public/comum/plano.js";
import { dataValida, hojeBrasil, daquiAUmAno } from "../../public/comum/datas.js";

export const onRequestGet = rotaGet(async (env) => {
  const [pesos, perfil, desafio_inicio] = await Promise.all([pesosAtivos(env), perfilAtual(env), inicioDoDesafio(env)]);
  return { perfil, desafio_inicio, peso_g: pesos.at(-1)?.peso_g ?? null, peso_id: pesos.at(-1)?.id ?? null, hoje: hojeBrasil() };
});

// Todos os campos são conferidos antes de gravar qualquer um.
function data(v, minimo, maximo, codigo) {
  if (!dataValida(v, minimo) || v > maximo) recusar(codigo);
  return v;
}
export const onRequestPost = rotaPost(async (env, c) => {
  const altura = opcional(c.altura_cm, (v) => inteiro(v, 100, 250, "altura_invalida"));
  const nascimento = opcional(c.nascimento, (v) => data(v, "1900-01-01", hojeBrasil(), "nascimento_invalido"));
  const sexo = opcional(c.sexo, (v) => (v === "homem" || v === "mulher" ? v : recusar("sexo_invalido")));
  const fator = FATORES.some(([f]) => f === c.fator) ? c.fator : c.fator === undefined ? plano.fatorPadrao : recusar("fator_invalido");
  const metaKcal = opcional(c.meta_kcal, (v) => inteiro(v, 500, 10000, "meta_invalida"));
  const metaProteina = opcional(c.meta_proteina, (v) => inteiro(v, 10, 500, "meta_invalida"));
  const kg = opcional(c.kg, (v) => numero(v, 25, 350, "peso_invalido"));
  const inicio = opcional(c.desafio_inicio, (v) => data(v, "2000-01-01", daquiAUmAno(hojeBrasil()), "inicio_invalido"));
  await env.DB
    .prepare("INSERT INTO perfil (id, altura_cm, nascimento, sexo, fator, meta_kcal, meta_proteina) VALUES (1, ?, ?, ?, ?, ?, ?) ON CONFLICT (id) DO UPDATE SET altura_cm = excluded.altura_cm, nascimento = excluded.nascimento, sexo = excluded.sexo, fator = excluded.fator, meta_kcal = excluded.meta_kcal, meta_proteina = excluded.meta_proteina")
    .bind(altura, nascimento, sexo, fator, metaKcal, metaProteina).run();
  // Campo apagado limpa o início; campo não enviado mantém.
  if (inicio === null && c.desafio_inicio !== undefined) await env.DB.prepare("DELETE FROM desafio_inicio").run();
  if (inicio) await env.DB.prepare("INSERT INTO desafio_inicio (id, data) VALUES (1, ?) ON CONFLICT (id) DO UPDATE SET data = excluded.data").bind(inicio).run();
  // Só existem onde o plano deixa ligar e desligar (colunas da migração 0005).
  if (plano.opcionais) {
    for (const coluna of ["lembrete_mensal", "desafio_ligado"]) {
      if (typeof c[coluna] === "boolean") await env.DB.prepare("UPDATE perfil SET " + coluna + " = ? WHERE id = 1").bind(Number(c[coluna])).run();
    }
  }
  // Só grava peso se mudou em relação ao último.
  const pesoG = kg === null ? null : Math.round(kg * 100) * 10;
  if (pesoG !== null && pesoG !== (await pesosAtivos(env)).at(-1)?.peso_g) await gravarPeso(env, hojeBrasil(), pesoG, null);
});
