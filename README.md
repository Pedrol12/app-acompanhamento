# Acompanhamento

App para registrar comida, treino e peso e acompanhar o déficit de calorias do dia. Uso pessoal, um usuário por instalação.

## Nesta etapa

- Servidor em Cloudflare Pages Functions, em JavaScript puro
- Banco D1 (SQLite) com o esquema inicial
- Entrada com senha única: sessão de 30 dias em cookie assinado e limite de 5 tentativas a cada 15 minutos
- App Android em Kotlin (`android/`): entrada com senha e tela Hoje, com lançamentos sem internet

## Próximas etapas

- Rotas dos registros do dia, cardápio, treino e desafio diário
- Lançamento por foto, texto e áudio
- Demais telas do app Android

## Rodar no computador

Precisa do Node 22.13 ou mais novo.

```
npm install
cp .dev.vars.example .dev.vars
npm run dev
```

Defina a senha no `.dev.vars` e abra http://localhost:8788.

## Testes

```
npm test
```

Cada execução cria um banco temporário e apaga no fim.

## Pastas

- `functions/`: rotas da API e regras de acesso
- `migrations/`: esquema do banco
- `public/`: telas
- `android/`: app em Kotlin
- `tests/`: testes da API
