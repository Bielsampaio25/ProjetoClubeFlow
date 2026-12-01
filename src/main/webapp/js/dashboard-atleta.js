
(() => {
    const API = "https://projetoclubeflow.onrender.com/api/dashboard-atleta";

    const texto = (id, valor, fallback = "—") => {
        const elemento = document.getElementById(id);
        if (!elemento) return;

        elemento.textContent =
            valor === null || valor === undefined || valor === ""
                ? fallback
                : valor;
    };

    const numero = (valor, casas = 1) => {
        if (valor === null || valor === undefined || valor === "") {
            return "—";
        }

        const n = Number(valor);

        return Number.isFinite(n)
            ? n.toLocaleString("pt-BR", {
                minimumFractionDigits: casas,
                maximumFractionDigits: casas
            })
            : "—";
    };

    async function carregarPainel() {
        try {
            const resposta = await fetch(API, {
                method: "GET",
                credentials: "include",
                headers: {
                    Accept: "application/json"
                },
                cache: "no-store"
            });

            if (!resposta.ok) {
                throw new Error(`HTTP ${resposta.status}`);
            }

            const dados = await resposta.json();

            if (dados.sucesso === false) {
                throw new Error(dados.mensagem || "Erro ao carregar painel.");
            }

            texto("gols", dados.gols);
            texto("assistencias", dados.assistencias);
            texto("jogos", dados.jogos);

            texto(
                "nota",
                dados.notaMedia === null
                    ? null
                    : numero(dados.notaMedia)
            );

            texto("indice", dados.indice);
            texto("sequencia", dados.sequencia);

            texto(
                "XP",
                Number(dados.xpTotal || 0).toLocaleString("pt-BR")
            );

            texto("nivel", dados.nivel);
            texto("nivelGamificacao", `Nível ${dados.nivel}`);

            texto(
                "xpGamificacao",
                `${Number(dados.xpTotal || 0).toLocaleString("pt-BR")} XP`
            );

            texto("XPFalta", dados.xpRestante);
            texto("oportunidades", dados.oportunidades, "0");
            texto("categoriaDesempenho", dados.categoria);

            const progresso = document.getElementById("xpProgresso");

            if (progresso) {
                progresso.style.width = `${Math.max(
                    0,
                    Math.min(100, Number(dados.porcentagemXP || 0))
                )}%`;
            }

            const indiceVisual = document.getElementById("indiceVisual");

            if (indiceVisual) {
                indiceVisual.style.width = `${Math.max(
                    0,
                    Math.min(100, Number(dados.indice || 0))
                )}%`;
            }

            const mensagem = document.getElementById("mensagemDashboard");

            if (mensagem) {
                mensagem.hidden = true;
            }

        } catch (erro) {
            console.error("Erro ao carregar os dados do painel:", erro);

            const mensagem = document.getElementById("mensagemDashboard");

            if (mensagem) {
                mensagem.hidden = false;
                mensagem.textContent =
                    "Não foi possível carregar os dados do painel. Atualize a página ou tente novamente.";
            }
        }
    }

    if (document.readyState === "loading") {
        document.addEventListener(
            "DOMContentLoaded",
            carregarPainel,
            { once: true }
        );
    } else {
        carregarPainel();
    }
})();