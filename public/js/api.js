// Conversa com o servidor e traduz os códigos de erro para frases.
const MENSAGENS = {
  senha_errada: "Senha errada.",
  senha_invalida: "Digite a senha.",
  muitas_tentativas: "Muitas tentativas. Espere 15 minutos.",
  login_indisponivel: "A senha ainda não foi configurada no servidor.",
  sem_conexao: "Sem conexão. Confira a internet.",
};
async function pedir(caminho, corpo) {
  let resposta, dados;
  try {
    resposta = await fetch(caminho, corpo === undefined ? {} : { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(corpo) });
    dados = await resposta.json();
  } catch (e) {
    dados = { error: "sem_conexao" };
  }
  if (resposta?.ok && !dados.error) return dados;
  throw Object.assign(new Error(MENSAGENS[dados.error] || "Não deu certo. Tente de novo."), { codigo: dados.error });
}
export const buscar = (caminho) => pedir(caminho);
export const enviar = (caminho, corpo = {}) => pedir(caminho, corpo);
