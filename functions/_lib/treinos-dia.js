// Junta, por treino, os exercícios de um dia com o tempo, a conclusão e o valor da IA (tabela treinos_dia).

export async function linhasDosTreinos(env, data) {
  try {
    return (await env.DB.prepare("SELECT * FROM treinos_dia WHERE data = ?").bind(data).all()).results;
  } catch {
    return []; // banco ainda sem a migração 0003: o app segue, com o tempo estimado
  }
}
export function juntarTreinos(linhas, exercicios) {
  const ids = [...new Set([...exercicios.map((e) => e.treino), ...linhas.filter((l) => l.concluido || l.musculacao_min).map((l) => l.treino)])];
  return ids.map((treino) => {
    const l = linhas.find((x) => x.treino === treino);
    return {
      treino, exercicios: exercicios.filter((e) => e.treino === treino), musculacaoMin: l?.musculacao_min ?? 0, concluido: Boolean(l?.concluido),
      ia: l?.ia_kcal == null ? null : { kcal: l.ia_kcal, assinatura: l.ia_assinatura },
    };
  });
}
