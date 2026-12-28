# App Android

Kotlin e Jetpack Compose. Primeira parte: entrada com senha e tela Hoje.

- Refeições, comida por fora e bebida, com o resumo de calorias e proteína do dia
- Lançamento sem internet: fica guardado no aparelho (Room) e é enviado em ordem quando a rede volta (WorkManager), sem duplicar
- Sessão cifrada com o Android Keystore e dados fora do backup

O plano em `app/src/main/assets/plano.json` é de exemplo.

O servidor deste repositório ainda só tem a entrada com senha. As rotas dos registros do dia, que o app usa, entram na próxima etapa.

## Compilar

Precisa do Android SDK e do JDK 17 ou mais novo.

```
./gradlew assembleDebug
```

O endereço do servidor vem da compilação:

- debug: `http://10.0.2.2:8788` (o `npm run dev` visto do emulador) ou `-PservidorDebug=https://...`
- release: `-Pservidor=https://...`, obrigatório e só HTTPS

## Testes

```
./gradlew testDebugUnitTest
```

Cálculo, fila de envios, dia sem internet e tela Hoje. Os testes de `androidTest` (banco e envio em segundo plano) precisam de um emulador.
