(() => {
    const contexto = location.pathname.split("/").filter(Boolean)[0] || "";
    const URL_PERFIL = `/${contexto}/perfilClube`;

    const set = (id, valor, fallback = "—") => {
        const elemento = document.getElementById(id);
        if (elemento) {
            elemento.textContent = valor ?? fallback;
        }
    };

    async function carregarPerfilClube() {
        try {
            const resposta = await fetch(URL_PERFIL, {
                method: "GET",
                credentials: "same-origin",
                headers: {
                    Accept: "application/json"
                },
                cache: "no-store"
            });

            const texto = await resposta.text();

            let dados;

            try {
                dados = JSON.parse(texto);
            } catch {
                throw new Error(
                    `Resposta inválida do servidor (HTTP ${resposta.status}): ${texto}`
                );
            }

            if (!resposta.ok) {
                throw new Error(
                    dados.erro ||
                    dados.mensagem ||
                    `Erro HTTP ${resposta.status}`
                );
            }

            set("nomeClube", dados.nomeClube);
            set(
                "localClube",
                [dados.cidade, dados.estado].filter(Boolean).join(" · ")
            );
            set(
                "bioClubePerfil",
                dados.bio || "Instituição esportiva no Club Flow."
            );
            set("divisaoClubePerfil", dados.divisao || "Clube");
            set("numeroAtletas", dados.numeroAtletas ?? 0);
            set("numeroAtletasResumo", dados.numeroAtletas ?? 0);
            set("numeroOportunidades", dados.numeroOportunidades ?? 0);
            set("numeroPublicacoes", dados.numeroPublicacoes ?? 0);
            set("numeroInteracoes", dados.numeroInteracoes ?? 0);

            console.log("Perfil do clube carregado com sucesso.", dados);

        } catch (erro) {
            console.error("Erro ao carregar perfil do clube:", erro);
        }
    }

    if (document.readyState === "loading") {
        document.addEventListener(
            "DOMContentLoaded",
            carregarPerfilClube,
            { once: true }
        );
    } else {
        carregarPerfilClube();
    }
})();