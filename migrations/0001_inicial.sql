-- Unidades: gramas, mililitros, minutos; kcal e proteína (g) como número. Nada é apagado: cancelado_em marca.
CREATE TABLE perfil (
  id INTEGER PRIMARY KEY CHECK (id = 1),
  altura_cm INTEGER,
  nascimento TEXT,
  sexo TEXT CHECK (sexo IN ('homem', 'mulher')),
  fator REAL NOT NULL DEFAULT 1.2,
  meta_kcal INTEGER,
  meta_proteina INTEGER
);

-- Começo da contagem do desafio: a primeira anotação (ou o que for escolhido no perfil).
CREATE TABLE desafio_inicio (
  id INTEGER PRIMARY KEY CHECK (id = 1),
  data TEXT NOT NULL
);

CREATE TABLE pesos (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  data TEXT NOT NULL,
  peso_g INTEGER NOT NULL CHECK (peso_g > 0),
  criado_em INTEGER NOT NULL,
  cancelado_em INTEGER,
  chave_envio TEXT UNIQUE
);
CREATE UNIQUE INDEX pesos_um_por_dia ON pesos (data) WHERE cancelado_em IS NULL;

-- Comidas e bebidas. Nome, kcal e proteína são a cópia do momento.
CREATE TABLE registros (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  data TEXT NOT NULL,
  semana TEXT NOT NULL, -- segunda-feira da semana
  tipo TEXT NOT NULL CHECK (tipo IN ('refeicao', 'alimento', 'bebida')),
  refeicao TEXT, -- só nas refeições do plano
  nome TEXT NOT NULL,
  detalhe TEXT NOT NULL DEFAULT '',
  kcal REAL NOT NULL CHECK (kcal >= 0),
  proteina REAL CHECK (proteina >= 0), -- vazio = não informada
  livre INTEGER NOT NULL DEFAULT 0,
  criado_em INTEGER NOT NULL,
  cancelado_em INTEGER,
  chave_envio TEXT UNIQUE
);
CREATE INDEX registros_data ON registros (data);
CREATE UNIQUE INDEX registros_refeicao ON registros (data, refeicao) WHERE refeicao IS NOT NULL AND cancelado_em IS NULL;
-- Refeição livre: os itens marcados de uma semana são todos do mesmo dia (o INSERT da rota garante).
CREATE INDEX registros_livre ON registros (semana) WHERE livre = 1 AND cancelado_em IS NULL;

-- Alimentos digitados à mão, para reutilizar.
CREATE TABLE alimentos_meus (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  nome TEXT NOT NULL,
  nome_chave TEXT NOT NULL UNIQUE,
  kcal REAL NOT NULL CHECK (kcal >= 0),
  proteina REAL CHECK (proteina >= 0),
  criado_em INTEGER NOT NULL,
  cancelado_em INTEGER
);

CREATE TABLE dias (
  data TEXT PRIMARY KEY,
  fechado INTEGER NOT NULL DEFAULT 0,
  so_agua INTEGER NOT NULL DEFAULT 0,
  musculacao_min INTEGER NOT NULL DEFAULT 0, -- tempo total informado; 0 = estimar pelas séries
  treino_concluido INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE exercicios (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  data TEXT NOT NULL,
  nome TEXT NOT NULL,
  criado_em INTEGER NOT NULL,
  cancelado_em INTEGER,
  chave_envio TEXT UNIQUE
);
CREATE UNIQUE INDEX exercicios_um_por_dia ON exercicios (data, nome) WHERE cancelado_em IS NULL;

-- Cada série do exercício. Regravar o exercício cria outra linha em exercicios, com as suas séries.
CREATE TABLE exercicio_series (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  exercicio_id INTEGER NOT NULL REFERENCES exercicios (id),
  ordem INTEGER NOT NULL,
  reps INTEGER CHECK (reps > 0),
  peso_g INTEGER CHECK (peso_g >= 0),
  UNIQUE (exercicio_id, ordem)
);

CREATE TABLE cardios (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  data TEXT NOT NULL,
  nome TEXT NOT NULL,
  met REAL NOT NULL,
  minutos INTEGER NOT NULL CHECK (minutos > 0),
  criado_em INTEGER NOT NULL,
  cancelado_em INTEGER,
  chave_envio TEXT UNIQUE
);
CREATE INDEX cardios_data ON cardios (data);

-- status: 'tudo', 'parte' ou 'nao' (vazio = ainda não anotou).
CREATE TABLE desafio (
  data TEXT PRIMARY KEY,
  flexao TEXT CHECK (flexao IN ('tudo', 'parte', 'nao')),
  flexao_qtd INTEGER,
  abdominal TEXT CHECK (abdominal IN ('tudo', 'parte', 'nao')),
  abdominal_qtd INTEGER,
  dor INTEGER NOT NULL DEFAULT 0
);

-- Tentativas de login (guarda só o hash do IP).
CREATE TABLE tentativas (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  chave TEXT NOT NULL,
  criado_em INTEGER NOT NULL
);
CREATE INDEX tentativas_chave ON tentativas (chave, criado_em);
