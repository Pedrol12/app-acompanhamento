// Frases para os códigos de erro do servidor (as mesmas da web).
package br.com.acompanhamento.dados

import br.com.acompanhamento.calculo.diaMes

private val MENSAGENS = mapOf(
    "senha_errada" to "Senha errada.",
    "senha_invalida" to "Digite a senha.",
    "muitas_tentativas" to "Muitas tentativas. Espere 15 minutos.",
    "login_indisponivel" to "A senha ainda não foi configurada no servidor.",
    "data_invalida" to "Data inválida.",
    "data_futura" to "A data não pode ser no futuro.",
    "quantidade_invalida" to "Quantidade inválida (de 0,1 a 50).",
    "nome_invalido" to "Escreva o nome.",
    "kcal_invalida" to "Calorias inválidas.",
    "proteina_invalida" to "Proteína inválida.",
    "alimento_invalido" to "Escolha o alimento.",
    "alimento_existe" to "Já existe um alimento salvo com esse nome. Escolha-o na busca.",
    "ml_invalido" to "Informe os ml (número inteiro).",
    "bebida_invalida" to "Escolha a bebida.",
    "envio_cancelado" to "Isso já tinha sido salvo e desfeito. Lance de novo.",
    "ja_tem_bebida" to "Já há bebida lançada neste dia.",
    "sem_comida" to "Lance pelo menos uma comida antes de fechar o dia.",
    "nao_encontrado" to "Isso já tinha sido desfeito.",
    "sem_conexao" to "Sem conexão. Confira a internet.",
)

fun mensagem(codigo: String, dia: String? = null): String =
    if (codigo == "livre_usada") "A refeição livre desta semana já foi usada" + (dia?.let { " em " + diaMes(it) } ?: "") + "."
    else MENSAGENS[codigo] ?: "Não deu certo. Tente de novo."
