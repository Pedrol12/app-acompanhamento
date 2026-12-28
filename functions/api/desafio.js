// POST /api/desafio { data, exercicio, status, quantidade } ou { data, dor }: anota o desafio do dia.
import { rotaPost, dataDeRegistro, inteiro, recusar } from "../_lib/validacao.js";
import { montarDia } from "../_lib/dia.js";
import { inicioDoDesafio } from "../_lib/banco.js";
import { plano } from "../../public/comum/plano.js";

// A primeira anotação marca o começo da contagem (se o perfil ainda não definiu).
const gravar = (env, data, colunas, valores) => env.DB.batch([
  env.DB.prepare("INSERT INTO desafio (data, " + colunas.join(", ") + ") VALUES (?" + ", ?".repeat(colunas.length) + ") ON CONFLICT (data) DO UPDATE SET " +
    colunas.map((c) => c + " = excluded." + c).join(", ")).bind(data, ...valores),
  env.DB.prepare("INSERT INTO desafio_inicio (id, data) VALUES (1, ?) ON CONFLICT (id) DO NOTHING").bind(data),
]);

export const onRequestPost = rotaPost(async (env, c) => {
  const data = dataDeRegistro(c.data);
  const inicio = await inicioDoDesafio(env);
  if (inicio && data < inicio) recusar("desafio_nao_comecou", 409);
  if (typeof c.dor === "boolean") return void (await gravar(env, data, ["dor"], [Number(c.dor)]));
  const ex = plano.desafio.exercicios.find((e) => e.id === c.exercicio) ?? recusar("exercicio_invalido");
  if (!["tudo", "parte", "nao"].includes(c.status)) recusar("status_invalido");
  const meta = (await montarDia(env, data)).desafio.metas[ex.coluna];
  const qtd = c.status === "tudo" ? meta : c.status === "nao" ? 0 : inteiro(c.quantidade, 1, meta - 1, "parte_invalida");
  await gravar(env, data, [ex.coluna, ex.coluna + "_qtd"], [c.status, qtd]);
});
