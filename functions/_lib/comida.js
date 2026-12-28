// Monta a cópia (nome, kcal, proteína) de cada tipo de registro a partir das fontes únicas. O servidor é quem calcula.
import { recusar, numero, inteiro, opcional, nomeLimpo } from "./validacao.js";
import { REFEICOES, pratosDaRefeicao } from "../../public/comum/plano.js";
import { ALIMENTOS } from "../../public/comum/alimentos.js";
import { BEBIDAS } from "../../public/comum/bebidas.js";
import { diaDaSemana } from "../../public/comum/datas.js";

const fmt = (n) => String(n).replace(".", ",");
// Nome comparado sem acento e sem maiúscula ("Pão" = "pao").
export const chaveDoNome = (t) => t.normalize("NFD").replace(/\p{M}/gu, "").toLocaleLowerCase("pt-BR");

// Aceita o prato de qualquer dia da semana. Sem prato informado, vale o do dia.
function refeicao(c, data) {
  const [id, rotulo] = REFEICOES.find(([x]) => x === c.refeicao) ?? recusar("refeicao_invalida");
  const pedido = c.prato ?? c.opcao ?? "";
  const pratos = pratosDaRefeicao(id);
  const prato = pedido === "" && !pratos.some((x) => x.prato === "") ? String(diaDaSemana(data)) : pedido;
  const p = pratos.find((x) => x.prato === prato);
  if (!p) recusar("refeicao_invalida");
  return { refeicao: id, nome: p.nome, detalhe: rotulo, kcal: p.kcal, proteina: p.proteina };
}

// Alimento da lista, salvo por ele ou novo. "salvar" devolve o alimento novo a guardar.
async function alimento(env, c) {
  const qtd = numero(c.quantidade, 0.1, 50, "quantidade_invalida");
  let base, salvar = null;
  if (c.alimento) {
    base = ALIMENTOS.find((a) => a.id === c.alimento);
  } else if (c.meu !== undefined) {
    inteiro(c.meu, 1, Number.MAX_SAFE_INTEGER, "alimento_invalido");
    const m = await env.DB.prepare("SELECT nome, kcal, proteina FROM alimentos_meus WHERE id = ? AND cancelado_em IS NULL").bind(c.meu).first();
    base = m && { ...m, porcao: "porção" };
  } else if (c.novo && typeof c.novo === "object") {
    salvar = {
      nome: nomeLimpo(c.novo.nome),
      kcal: numero(c.novo.kcal, 0, 5000, "kcal_invalida"),
      proteina: opcional(c.novo.proteina, (v) => numero(v, 0, 500, "proteina_invalida")),
      atualizar: c.atualizar === true,
    };
    const salvo = await env.DB.prepare("SELECT id, nome, kcal, proteina FROM alimentos_meus WHERE nome_chave = ? AND cancelado_em IS NULL").bind(chaveDoNome(salvar.nome)).first();
    if (salvo && !salvar.atualizar) recusar("alimento_existe", 409, { salvo });
    base = { ...salvar, porcao: "porção" };
  }
  if (!base) recusar("alimento_invalido");
  return { nome: base.nome, detalhe: fmt(qtd) + " x " + base.porcao, kcal: base.kcal * qtd, proteina: base.proteina === null ? null : base.proteina * qtd, salvar };
}

function bebida(c) {
  const ml = inteiro(c.ml, 1, 5000, "ml_invalido");
  if (c.bebida === "outra") {
    return { nome: nomeLimpo(c.nome), detalhe: ml + " ml", kcal: numero(c.kcal, 0, 5000, "kcal_invalida"), proteina: 0 };
  }
  const b = BEBIDAS.find((x) => x.id === c.bebida);
  if (!b) recusar("bebida_invalida");
  return { nome: b.nome, detalhe: ml + " ml", kcal: (b.kcal100 * ml) / 100, proteina: (b.proteina100 * ml) / 100 };
}

export async function montarRegistro(env, c, data) {
  if (c.tipo === "refeicao") return refeicao(c, data);
  if (c.tipo === "alimento") return alimento(env, c);
  if (c.tipo === "bebida") return { ...bebida(c), deixaDeSerSoAgua: c.bebida !== "agua" };
  return recusar("tipo_invalido");
}
