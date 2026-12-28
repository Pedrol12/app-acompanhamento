-- Medidas do corpo, em milímetros (1 casa em cm). Um registro por dia; anotar de novo completa o mesmo.
CREATE TABLE medidas (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  data TEXT NOT NULL,
  cintura_mm INTEGER,
  braco_mm INTEGER,
  peito_mm INTEGER,
  coxa_mm INTEGER,
  criado_em INTEGER NOT NULL,
  cancelado_em INTEGER
);
CREATE UNIQUE INDEX medidas_um_por_dia ON medidas (data) WHERE cancelado_em IS NULL;
