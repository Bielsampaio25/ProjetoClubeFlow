(() => {
    // Caminho relativo no Tomcat (inclusive contexto local); domínio do Java no Vercel.
    const URL_PERFIL = location.hostname.endsWith(".vercel.app")
        ? "https://projetoclubeflow.onrender.com/perfilClube"
        : new URL("../perfilClube", location.href).href;

    const $ = id => document.getElementById(id);
    const form = $("formPerfilClube");
    let fotoNova = null;
    let fotoOriginal = null;
    let nomeOriginal = "Clube";
    let lendoFoto = false;
    const inputFoto = $("fotoPerfilClubeInput");
    const botaoFoto = $("mudarFotoClube");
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

    function renderizarAvatar(id, nome, foto) {
        const avatar = $(id);
        if (!avatar) return;
        avatar.textContent = iniciais(nome);
        if (!foto || !/^data:image\/(jpeg|png);base64,/i.test(foto)) return;
        const img = document.createElement("img");
        img.alt = `Foto de ${nome}`;
        img.style.cssText = "display:block;width:100%;height:100%;object-fit:cover;border-radius:50%;min-width:0;min-height:0";
        img.addEventListener("error", () => { avatar.textContent = iniciais(nome); }, {once: true});
        img.src = foto;
        avatar.replaceChildren(img);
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
        nomeOriginal = nome;
        fotoOriginal = dados.fotoPerfil || null;
        renderizarAvatar("avatarClube", nome, fotoOriginal);
        renderizarAvatar("iniciaisClube", nome, fotoOriginal);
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
                inputFoto.disabled = false;
                botaoFoto.disabled = false;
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
        botaoFoto.addEventListener("click", () => inputFoto.click());
        inputFoto.addEventListener("change", async () => {
            const arquivo = inputFoto.files[0];
            if (!arquivo) return;
            const msg = $("mensagemFotoClube");
            msg.className = "";
            if (!["image/jpeg", "image/png"].includes(arquivo.type) || arquivo.size > 2 * 1024 * 1024 || !arquivo.size) {
                msg.textContent = "Selecione uma imagem JPG ou PNG de até 2 MB.";
                msg.className = "erro";
                inputFoto.value = "";
                return;
            }
            lendoFoto = true;
            botaoFoto.disabled = true;
            $("salvarPerfilClube").disabled = true;
            try {
                const url = await new Promise((resolve, reject) => {
                    const leitor = new FileReader();
                    leitor.onload = () => resolve(leitor.result);
                    leitor.onerror = () => reject(new Error("Não foi possível ler a foto."));
                    leitor.readAsDataURL(arquivo);
                });
                const imagem = new Image();
                imagem.src = url;
                await imagem.decode();
                if (imagem.naturalWidth > 4096 || imagem.naturalHeight > 4096 || imagem.naturalWidth * imagem.naturalHeight > 8000000) {
                    throw new Error("A foto deve ter até 4096 pixels por lado e 8 megapixels.");
                }
                fotoNova = url;
                renderizarAvatar("iniciaisClube", $("nomeClubeInput").value || nomeOriginal, fotoNova);
                msg.textContent = "Nova foto selecionada. Salve as alterações para confirmar.";
            } catch (erro) {
                msg.textContent = erro.message || "Imagem inválida.";
                msg.className = "erro";
            } finally {
                lendoFoto = false;
                inputFoto.value = "";
                botaoFoto.disabled = false;
                $("salvarPerfilClube").disabled = false;
            }
        });
        $("cancelarPerfilClube").addEventListener("click", () => {
            location.href = "./perfil-clube.html";
        });
        form.addEventListener("submit", async event => {
            event.preventDefault();
            if (lendoFoto || !form.reportValidity()) return;
            const dados = Object.fromEntries(new FormData(form));
            for (const chave of Object.keys(dados)) dados[chave] = dados[chave].trim();
            if (fotoNova) dados.fotoPerfil = fotoNova;
            const botao = $("salvarPerfilClube");
            $("camposPerfilClube").disabled = true;
            inputFoto.disabled = true;
            botaoFoto.disabled = true;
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
                inputFoto.disabled = false;
                botaoFoto.disabled = false;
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
