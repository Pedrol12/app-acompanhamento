-- Treino escolhido pelo nome: cada exercício, tempo, conclusão e valor da IA passa a ser de um treino.
-- O que já existe vai para o treino do dia da semana em que foi feito (0 = domingo).
ALTER TABLE exercicios ADD COLUMN treino TEXT;
UPDATE exercicios SET treino = CASE strftime('%w', data) WHEN '1' THEN 'peito' WHEN '2' THEN 'costas' WHEN '3' THEN 'cardio' WHEN '4' THEN 'perna' WHEN '5' THEN 'cardio' ELSE 'outro' END;
DROP INDEX exercicios_um_por_dia;
CREATE UNIQUE INDEX exercicios_um_por_treino ON exercicios (data, treino, nome) WHERE cancelado_em IS NULL;

CREATE TABLE treinos_dia (
  data TEXT NOT NULL,
  treino TEXT NOT NULL,
  musculacao_min INTEGER NOT NULL DEFAULT 0, -- tempo total informado; 0 = estimar pelas séries
  concluido INTEGER NOT NULL DEFAULT 0,
  ia_kcal REAL,
  ia_assinatura TEXT,
  PRIMARY KEY (data, treino)
);
-- As colunas antigas de tempo em "dias" ficam, sem uso.
INSERT INTO treinos_dia (data, treino, musculacao_min, concluido, ia_kcal, ia_assinatura)
  SELECT data, CASE strftime('%w', data) WHEN '1' THEN 'peito' WHEN '2' THEN 'costas' WHEN '3' THEN 'cardio' WHEN '4' THEN 'perna' WHEN '5' THEN 'cardio' ELSE 'outro' END,
    musculacao_min, treino_concluido, ia_kcal, ia_assinatura
  FROM dias WHERE musculacao_min > 0 OR treino_concluido = 1 OR ia_kcal IS NOT NULL;
