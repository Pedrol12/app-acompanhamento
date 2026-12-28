-- Estimativas por foto e texto (rotas na próxima etapa). Só acrescenta: não muda nem apaga o que já existe.
CREATE TABLE ia_usos (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  data TEXT NOT NULL, -- dia do uso, fuso de São Paulo
  tipo TEXT NOT NULL,
  criado_em INTEGER NOT NULL
);
CREATE INDEX ia_usos_data ON ia_usos (data);

ALTER TABLE registros ADD COLUMN origem TEXT; -- 'foto' quando veio da estimativa pela foto
ALTER TABLE dias ADD COLUMN ia_kcal REAL; -- gasto da musculação confirmado por ele
ALTER TABLE dias ADD COLUMN ia_assinatura TEXT; -- o treino para o qual o valor foi calculado
