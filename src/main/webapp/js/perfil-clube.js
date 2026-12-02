(() => {
    // Caminho relativo no Tomcat (inclusive contexto local); domínio do Java no Vercel.
    const URL_PERFIL = location.hostname.endsWith(".vercel.app")
        ? "https://projetoclubeflow.onrender.com/perfilClube"
        : new URL("../perfilClube", location.href).href;

    const $ = id => document.getElementById(id);
    const form = $("formPerfilClube");
    const campos = {
        nomeClube: "nomeClubeInput", cnpj: "cnpj", divisao: "divisao",
        email: "email", cidade: "cidade", estado: "estado",
        responsavel: "responsavel", cargo: "cargo", bio: "bio"
    };
    const divisoes = {
        "serie-a": "Série A / Primeira Divisão",
        "serie-b": "Série B / Segunda Divisão",
        "serie-c": "Série C / Terceira Divisão",
        base: "Categorias de Base",
        amador: "Futebol Amador / Liga Regional"
    };

    function set(id, valor) {
        if ($(id)) $(id).textContent = valor ?? "—";
    }

    function iniciais(nome) {
        return String(nome || "Clube").trim().split(/\s+/).filter(Boolean)
            .slice(0, 2).map(p => p[0].toUpperCase()).join("") || "CL";
    }

    function feedback(texto, erro = false) {
        const alvo = $("mensagem") || $("mensagemPerfil");
        if (alvo) {
            alvo.textContent = texto;
            alvo.className = erro ? "erro" : "sucesso";
        }
    }

    async function requisitar(opcoes = {}) {
        const resposta = await fetch(URL_PERFIL, {
            ...opcoes,
            credentials: "include",
            cache: "no-store",
            headers: { Accept: "application/json", ...(opcoes.headers || {}) }
        });
        let dados;
        try {
            dados = await resposta.json();
        } catch {
            throw new Error(`Resposta inválida do servidor (HTTP ${resposta.status}).`);
        }
        if (!resposta.ok || dados.sucesso === false) {
            throw new Error(dados.erro || dados.mensagem || `Erro HTTP ${resposta.status}`);
        }
        return dados;
    }

    function atualizarCabecalho(dados) {
        const nome = dados.nomeClube || "Clube";
        const divisao = divisoes[dados.divisao] || dados.divisao || "Clube";
        const conta = $("nomeClubeAccount");
        if (conta) {
            const texto = Array.from(conta.childNodes).find(n => n.nodeType === Node.TEXT_NODE);
            if (texto) texto.nodeValue = nome + " ";
            else conta.prepend(document.createTextNode(nome + " "));
        }
        set("divisaoClubeAccount", divisao);
        set("avatarClube", iniciais(nome));
        set("iniciaisClube", iniciais(nome));
    }

    async function carregar() {
        try {
            const dados = await requisitar();
            atualizarCabecalho(dados);
            if (form) {
                for (const [chave, id] of Object.entries(campos)) {
                    const elemento = $(id);
                    const valor = dados[chave] ?? "";
                    if (elemento.tagName === "SELECT" && valor &&
                            !Array.from(elemento.options).some(o => o.value === valor)) {
                        elemento.add(new Option(valor, valor));
                    }
                    elemento.value = valor;
                }
                set("nomeClubeEdicao", dados.nomeClube || "Clube");
                $("camposPerfilClube").disabled = false;
            } else {
                set("nomeClube", dados.nomeClube);
                set("localClube", [dados.cidade, dados.estado].filter(Boolean).join(" · ") || "—");
                set("bioClubePerfil", dados.bio || "Instituição esportiva no Club Flow.");
                set("divisaoClubePerfil", divisoes[dados.divisao] || dados.divisao || "Clube");
                set("responsavelCargoClube", [dados.responsavel, dados.cargo].filter(Boolean).join(" · "));
                set("numeroAtletas", dados.numeroAtletas ?? 0);
                set("numeroAtletasResumo", dados.numeroAtletas ?? 0);
                set("numeroOportunidades", dados.numeroOportunidades ?? 0);
                set("numeroPublicacoes", dados.numeroPublicacoes ?? 0);
                set("numeroInteracoes", dados.numeroInteracoes ?? 0);
            }
            feedback("");
        } catch (erro) {
            feedback(erro.message, true);
            console.error("Erro ao carregar perfil do clube:", erro);
        }
    }

    if (form) {
        $("cancelarPerfilClube").addEventListener("click", () => {
            location.href = "./perfil-clube.html";
        });
        form.addEventListener("submit", async event => {
            event.preventDefault();
            if (!form.reportValidity()) return;
            const dados = Object.fromEntries(new FormData(form));
            for (const chave of Object.keys(dados)) dados[chave] = dados[chave].trim();
            const botao = $("salvarPerfilClube");
            $("camposPerfilClube").disabled = true;
            botao.textContent = "Salvando...";
            feedback("");
            try {
                await requisitar({
                    method: "POST",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(dados)
                });
                location.href = "./perfil-clube.html?atualizado=1";
            } catch (erro) {
                feedback(erro.message, true);
                console.error("Erro ao salvar perfil:", erro);
            } finally {
                $("camposPerfilClube").disabled = false;
                botao.textContent = "Salvar alterações";
            }
        });
    }

    carregar().then(() => {
        if (!form && new URLSearchParams(location.search).get("atualizado") === "1" &&
                !$("mensagemPerfil")?.classList.contains("erro")) {
            feedback("Perfil atualizado com sucesso!");
            history.replaceState(null, "", location.pathname);
        }
    });
})();
