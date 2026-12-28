// Entrada com senha e saída.
import { buscar, enviar } from "./api.js";

const entrada = document.getElementById("entrada");
const sistema = document.getElementById("sistema");
const form = document.getElementById("form-entrada");
const aviso = form.querySelector(".aviso");

function mostrar(logado) {
  entrada.hidden = logado;
  sistema.hidden = !logado;
}
function avisar(texto) {
  aviso.textContent = texto;
  aviso.hidden = !texto;
}
form.addEventListener("submit", async (evento) => {
  evento.preventDefault();
  const botao = form.querySelector("button");
  avisar("");
  botao.disabled = true;
  try {
    await enviar("/api/conta/entrar", { senha: form.senha.value });
    form.reset();
    mostrar(true);
  } catch (e) {
    avisar(e.message);
  } finally {
    botao.disabled = false;
  }
});
document.getElementById("sair").addEventListener("click", () => enviar("/api/conta/sair").then(() => mostrar(false), (e) => console.error(e)));

buscar("/api/conta/eu").then(() => mostrar(true), (e) => {
  mostrar(false);
  if (e.codigo === "sem_conexao") avisar(e.message);
});
