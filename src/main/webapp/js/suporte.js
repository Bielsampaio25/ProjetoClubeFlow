const API_SUPORTE =
    "https://projetoclubeflow.onrender.com/api/suporte";

const formulario = document.getElementById("formChat");
const campoMensagem = document.getElementById("mensagem");
const areaMensagens = document.getElementById("mensagens");
const botaoEnviar = document.getElementById("enviarMensagem");

function adicionarMensagem(conteudo, tipo) {

    const mensagem = document.createElement("div");

    mensagem.classList.add("mensagem", tipo);

    mensagem.textContent = conteudo;

    areaMensagens.appendChild(mensagem);

    areaMensagens.scrollTop = areaMensagens.scrollHeight;

    return mensagem;
}

formulario.addEventListener("submit", async (event) => {

    event.preventDefault();

    const mensagem = campoMensagem.value.trim();

    if (!mensagem) {
        return;
    }

    adicionarMensagem(mensagem, "usuario");

    campoMensagem.value = "";

    botaoEnviar.disabled = true;

    const carregamento = adicionarMensagem(
        "Consultando o assistente...",
        "assistente"
    );

    try {

        const resposta = await fetch(API_SUPORTE, {
            method: "POST",

            headers: {
                "Content-Type": "application/json",
                "Accept": "application/json"
            },

            credentials: "include",

            body: JSON.stringify({
                mensagem: mensagem
            })
        });

        const tipoConteudo =
            resposta.headers.get("content-type") || "";

        const corpo = await resposta.text();

        console.log("Status HTTP:", resposta.status);
        console.log("Endpoint:", API_SUPORTE);

        if (!tipoConteudo.includes("application/json")) {

            console.error("Resposta inesperada:", corpo);

            throw new Error(
                `O servidor retornou uma resposta inválida (HTTP ${resposta.status}).`
            );
        }

        const dados = JSON.parse(corpo);

        if (!resposta.ok) {

            throw new Error(
                dados.resposta ||
                dados.mensagem ||
                `Erro ao consultar o suporte (HTTP ${resposta.status}).`
            );
        }

        if (!dados.resposta) {

            throw new Error(
                "O assistente retornou uma resposta vazia."
            );
        }

        carregamento.textContent = dados.resposta;

    } catch (erro) {

        carregamento.textContent =
            "Não foi possível obter uma resposta. Tente novamente.";

        console.error("Erro no suporte:", erro);

    } finally {

        botaoEnviar.disabled = false;

        campoMensagem.focus();

        areaMensagens.scrollTop = areaMensagens.scrollHeight;
    }
});