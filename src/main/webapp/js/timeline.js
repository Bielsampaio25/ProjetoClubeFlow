
(() => {
    const API = "../api/social/timeline";
    let postAtual = null;

    const $ = id => document.getElementById(id);

    const esc = s => String(s ?? "").replace(/[&<>"']/g, c => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    }[c]));

    const api = (acao, params = {}) =>
        `${API}?${new URLSearchParams({ acao, ...params })}`;

    function obterMime(mime) {
        return mime && /^[a-zA-Z0-9.+-]+\/[a-zA-Z0-9.+-]+$/.test(mime)
            ? mime
            : "image/jpeg";
    }

    function converterBytesParaBase64(bytes) {
        let binario = "";
        const tamanho = 8192;

        for (let i = 0; i < bytes.length; i += tamanho) {
            const trecho = bytes.slice(i, i + tamanho);
            binario += String.fromCharCode(...trecho);
        }

        return btoa(binario);
    }

    function converterArrayBytes(dados) {
        if (!Array.isArray(dados)) return null;

        const bytes = dados.map(valor => {
            const numero = Number(valor);

            if (!Number.isFinite(numero)) {
                return 0;
            }

            return numero & 255;
        });

        return converterBytesParaBase64(bytes);
    }

    function normalizarDados(dados) {
        if (dados == null || dados === "") return "";

        if (Array.isArray(dados)) {
            return converterArrayBytes(dados);
        }

        if (typeof dados !== "string") {
            return "";
        }

        let conteudo = dados.trim();

        if (!conteudo) return "";

        if (conteudo.startsWith("data:")) {
            return conteudo;
        }

        conteudo = conteudo.replace(/\s/g, "");

        if (!conteudo) return "";

        if (conteudo.startsWith("[") && conteudo.endsWith("]")) {
            try {
                const array = JSON.parse(conteudo);

                if (Array.isArray(array)) {
                    return converterArrayBytes(array);
                }
            } catch (e) {
                console.warn("Não foi possível interpretar os bytes da mídia.");
            }
        }

        if (/^-?\d+(,-?\d+)+$/.test(conteudo)) {
            const bytes = conteudo.split(",").map(Number);
            return converterBytesParaBase64(bytes.map(byte => byte & 255));
        }

        return conteudo;
    }

    function montarDataUrl(dados, mime = "image/jpeg") {
        if (!dados) return "";

        const tipo = obterMime(mime);
        const conteudo = normalizarDados(dados);

        if (!conteudo) return "";

        if (conteudo.startsWith("data:")) {
            return conteudo;
        }

        return `data:${tipo};base64,${conteudo}`;
    }

    function carregarFeed() {
        const box = $("timeline");

        if (!box) return;

        box.innerHTML = '<div class="notice">Carregando publicações...</div>';

        fetch(api("feed"))
            .then(async r => {
                if (r.status === 401) {
                    location.href = "../login.html";
                    return null;
                }

                const posts = await r.json();

                if (!r.ok) {
                    throw new Error(posts.mensagem || "Falha ao carregar feed.");
                }

                return posts;
            })
            .then(posts => {
                if (posts === null) return;

                if (!posts || !posts.length) {
                    box.innerHTML = `
                        <div class="notice">
                            Ainda não há publicações.
                            Seja o primeiro a compartilhar um momento!
                        </div>
                    `;
                    return;
                }

                box.innerHTML = posts.map(renderPost).join("");
            })
            .catch(erro => {
                console.error("Erro ao carregar timeline:", erro);

                box.innerHTML = `
                    <div class="notice">
                        Não foi possível carregar a timeline.
                    </div>
                `;
            });
    }

    function renderPost(p) {
        const iniciais = esc(
            (p.nome || "CF")
                .split(/\s+/)
                .slice(0, 2)
                .map(x => x[0])
                .join("")
        );

        const urlFoto = montarDataUrl(p.fotoPerfil, "image/jpeg");

        const foto = urlFoto
            ? `
                <img
                    class="timeline-avatar"
                    src="${esc(urlFoto)}"
                    alt="Foto de perfil"
                    onerror="this.style.display='none'"
                >
            `
            : `
                <div class="timeline-avatar initials">
                    ${iniciais}
                </div>
            `;

        const medias = (p.midias || []).map(m => {
            if (!m.arquivo) return "";

            const mime = obterMime(m.mime);
            const url = montarDataUrl(m.arquivo, mime);

            if (!url) return "";

            if (mime.startsWith("video/")) {
                return `
                    <video controls preload="metadata">
                        <source src="${esc(url)}" type="${esc(mime)}">
                        Seu navegador não suporta vídeos.
                    </video>
                `;
            }

            return `
                <img
                    src="${esc(url)}"
                    alt="Mídia da publicação"
                    loading="lazy"
                    onerror="this.style.display='none'"
                >
            `;
        }).join("");

        const dt = p.data
            ? new Date(p.data).toLocaleString("pt-BR")
            : "";

        return `
            <article class="timeline-post card" data-post="${esc(p.id)}">

                <header class="timeline-post-header">
                    ${foto}

                    <div>
                        <strong>${esc(p.nome)}</strong>

                        <small>
                            ${p.autorTipo === "CLUBE" ? "Clube" : "Atleta"}
                            · ${esc(dt)}
                        </small>
                    </div>
                </header>

                <div class="timeline-text">
                    ${esc(p.texto).replace(/\n/g, "<br>")}
                </div>

                <div class="timeline-media">
                    ${medias}
                </div>

                <div class="timeline-counts">
                    <span>${p.curtidas || 0} curtidas</span>
                    <span>${p.comentarios || 0} comentários</span>
                </div>

                <div class="timeline-actions">
                    <button
                        class="btn ${p.curtido ? "primary" : ""}"
                        data-like="${esc(p.id)}"
                        type="button"
                    >
                        ${p.curtido ? "♥ Curtido" : "♡ Curtir"}
                    </button>

                    <button
                        class="btn"
                        data-comments="${esc(p.id)}"
                        type="button"
                    >
                        Comentários
                    </button>
                </div>

            </article>
        `;
    }

    function setupDialogs() {
        const pub = $("Publicacao");
        const feed = $("Feed");
        const story = $("Story");

        $("fazerPublicacao")?.addEventListener("click", e => {
            e.preventDefault();
            pub?.showModal();
        });

        $("fecharPublicacao")?.addEventListener("click", () => {
            pub?.close();
        });

        $("publicarFeed")?.addEventListener("click", () => {
            pub?.close();
            feed?.showModal();
        });

        $("publicarStory")?.addEventListener("click", () => {
            pub?.close();
            story?.showModal();
        });

        $("fecharFeed")?.addEventListener("click", () => {
            feed?.close();
        });

        $("fecharStory")?.addEventListener("click", () => {
            story?.close();
        });

        $("removerArquivo")?.addEventListener("click", () => {
            const arquivo = $("arquivoFeed");
            const preview = $("previewFeed");

            if (arquivo) arquivo.value = "";

            if (preview) {
                preview.innerHTML = "<p>Nenhum arquivo selecionado</p>";
            }
        });

        $("arquivoFeed")?.addEventListener("change", previewFiles);

        $("formFeed")?.addEventListener("submit", publicar);

        $("listaStories")?.addEventListener("click", e => {
            const b = e.target.closest("[data-story]");

            if (!b) return;

            const content = $("conteudoVisualizarStory");

            if (!content) return;

            const mime = obterMime(b.dataset.mime);
            const arquivo = b.dataset.file || "";
            const nome = b.dataset.name || "Clube";

            if (!arquivo) {
                content.innerHTML = `
                    <p>Não foi possível carregar a mídia do Story.</p>
                `;

                $("visualizarStory")?.showModal();
                return;
            }

            const url = montarDataUrl(arquivo, mime);

            if (!url) {
                content.innerHTML = `
                    <p>Não foi possível carregar a mídia do Story.</p>
                `;

                $("visualizarStory")?.showModal();
                return;
            }

            if (mime.startsWith("video/")) {
                content.innerHTML = `
                    <video controls autoplay>
                        <source src="${esc(url)}" type="${esc(mime)}">
                        Seu navegador não suporta vídeos.
                    </video>
                `;
            } else {
                content.innerHTML = `
                    <img
                        src="${esc(url)}"
                        alt="Story de ${esc(nome)}"
                        onerror="this.style.display='none'"
                    >
                `;
            }

            $("visualizarStory")?.showModal();
        });

        $("timeline")?.addEventListener("click", async e => {
            const like = e.target.closest("[data-like]");
            const comment = e.target.closest("[data-comments]");

            if (like) {
                await toggleLike(like.dataset.like);
                return;
            }

            if (comment) {
                postAtual = comment.dataset.comments;

                await carregarComentarios();

                $("Comentarios")?.showModal();
            }
        });

        $("btnEnviarComentarios")?.addEventListener(
            "click",
            enviarComentario
        );

        $("fecharVisualizacaoStory")?.addEventListener("click", () => {
            $("visualizarStory")?.close();
        });

        $("arquivoStory")?.addEventListener("change", previewStory);

        $("btnpublicarStory")?.addEventListener(
            "click",
            publicarStory
        );
    }

    function previewFiles() {
        const input = $("arquivoFeed");
        const preview = $("previewFeed");

        if (!input || !preview) return;

        const files = [...input.files];

        if (!files.length) {
            preview.innerHTML = "<p>Nenhum arquivo selecionado</p>";
            return;
        }

        preview.innerHTML = files.map(f => {
            const url = URL.createObjectURL(f);

            if (f.type.startsWith("video/")) {
                return `
                    <video controls src="${url}"></video>
                `;
            }

            return `
                <img src="${url}" alt="Prévia">
            `;
        }).join("");
    }

    async function publicar(e) {
        e.preventDefault();

        const form = new FormData();

        form.append("acao", "publicar");
        form.append("texto", $("legendaFeed").value);

        [...$("arquivoFeed").files].forEach(f => {
            form.append("arquivos", f);
        });

        try {
            const r = await fetch(API, {
                method: "POST",
                body: form
            });

            const d = await r.json();

            if (!r.ok) {
                throw new Error(
                    d.mensagem || "Falha ao publicar."
                );
            }

            $("Feed")?.close();

            $("legendaFeed").value = "";
            $("arquivoFeed").value = "";

            previewFiles();

            await carregarFeed();

        } catch (err) {
            console.error("Erro ao publicar:", err);
            alert(err.message || "Não foi possível publicar.");
        }
    }

    async function toggleLike(id) {
        const form = new FormData();

        form.append("acao", "curtir");
        form.append("id", id);

        try {
            const r = await fetch(API, {
                method: "POST",
                body: form
            });

            if (!r.ok) {
                throw new Error("Falha ao curtir publicação.");
            }

            await carregarFeed();

        } catch (erro) {
            console.error("Erro ao curtir:", erro);
            alert("Não foi possível registrar a curtida.");
        }
    }

    async function carregarComentarios() {
        const box = $("sessaoComentarios");

        if (!box) return;

        box.innerHTML = "Carregando comentários...";

        try {
            const r = await fetch(
                api("comentarios", { id: postAtual })
            );

            const cs = await r.json();

            if (!r.ok) {
                throw new Error("Falha ao carregar comentários.");
            }

            box.innerHTML = cs.length
                ? cs.map(c => `
                    <p>
                        <strong>${esc(c.nome)}</strong>
                        ${esc(c.texto)}
                    </p>
                `).join("")
                : "<p>Seja o primeiro a comentar.</p>";

        } catch (erro) {
            console.error("Erro ao carregar comentários:", erro);
            box.textContent = "Erro ao carregar comentários.";
        }
    }

    async function enviarComentario() {
        const input = $("inputComentarios");

        if (!input) return;

        const texto = input.value.trim();

        if (!texto) return;

        const f = new FormData();

        f.append("acao", "comentar");
        f.append("id", postAtual);
        f.append("texto", texto);

        try {
            const r = await fetch(API, {
                method: "POST",
                body: f
            });

            const d = await r.json();

            if (!r.ok) {
                throw new Error(
                    d.mensagem || "Erro ao comentar."
                );
            }

            input.value = "";

            await carregarComentarios();
            await carregarFeed();

        } catch (e) {
            console.error("Erro ao comentar:", e);
            alert(e.message || "Erro ao comentar.");
        }
    }

    function previewStory() {
        const input = $("arquivoStory");
        const preview = $("previewStory");
        const botao = $("btnpublicarStory");

        if (!input || !preview || !botao) return;

        const file = input.files[0];

        if (!file) {
            preview.innerHTML = "";
            botao.disabled = true;
            return;
        }

        const url = URL.createObjectURL(file);

        preview.innerHTML = file.type.startsWith("video/")
            ? `<video controls src="${url}"></video>`
            : `<img src="${url}" alt="Story selecionado">`;

        botao.disabled = false;
    }

    async function publicarStory() {
        const file = $("arquivoStory")?.files[0];

        if (!file) return;

        const f = new FormData();

        f.append("acao", "publicarStory");
        f.append("arquivo", file);

        try {
            const r = await fetch(API, {
                method: "POST",
                body: f
            });

            const d = await r.json();

            if (!r.ok) {
                throw new Error(
                    d.mensagem || "Erro ao publicar Story."
                );
            }

            $("Story")?.close();

            $("arquivoStory").value = "";

            previewStory();

            await carregarStories();

        } catch (e) {
            console.error("Erro ao publicar Story:", e);
            alert(e.message || "Erro ao publicar Story.");
        }
    }

    async function carregarStories() {
        const row = $("listaStories");

        if (!row) return;

        try {
            const r = await fetch(api("stories"));
            const stories = await r.json();

            if (!r.ok) {
                throw new Error("Falha ao carregar Stories.");
            }

            row.innerHTML = stories.map(s => {
                const nome = s.nome || "Clube";
                const mime = obterMime(s.mime);

                // Converte bytes do Java para Base64 antes de colocar no atributo.
                const arquivo = normalizarDados(s.arquivo || "");

                const iniciais = nome
                    .split(/\s+/)
                    .slice(0, 2)
                    .map(x => x[0])
                    .join("");

                return `
                    <button
                        class="story"
                        type="button"
                        data-story="${esc(s.id)}"
                        data-mime="${esc(mime)}"
                        data-file="${esc(arquivo)}"
                        data-name="${esc(nome)}"
                    >
                        <span class="story-avatar">
                            ${esc(iniciais)}
                        </span>

                        <small>${esc(nome)}</small>
                    </button>
                `;
            }).join("");

        } catch (erro) {
            console.error("Erro ao carregar Stories:", erro);
            row.innerHTML = "";
        }
    }

    async function migrarPublicacoesClube() {
        if (!/rede-social-clube\.html$/.test(location.pathname)) {
            return;
        }

        const chave = "publicacoesClube";
        const marcador = "publicacoesClubeTimelineMigradas";

        try {
            const antigos = JSON.parse(
                localStorage.getItem(chave) || "[]"
            );

            const importados = new Set(
                JSON.parse(localStorage.getItem(marcador) || "[]")
            );

            if (!Array.isArray(antigos) || !antigos.length) {
                return;
            }

            for (const p of antigos) {
                if (!p?.id || importados.has(String(p.id))) {
                    continue;
                }

                const form = new FormData();

                form.append("acao", "publicar");
                form.append("texto", p.texto || "");

                for (const item of (p.arquivos || [])) {
                    if (!item.dados) continue;

                    const blob = await fetch(item.dados)
                        .then(r => r.blob());

                    form.append(
                        "arquivos",
                        blob,
                        item.nome || "media"
                    );
                }

                const r = await fetch(API, {
                    method: "POST",
                    body: form
                });

                if (!r.ok) continue;

                importados.add(String(p.id));

                localStorage.setItem(
                    marcador,
                    JSON.stringify([...importados])
                );
            }

            await carregarFeed();

        } catch (e) {
            console.warn(
                "Não foi possível migrar publicações antigas do clube",
                e
            );
        }
    }

    document.addEventListener("DOMContentLoaded", () => {
        setupDialogs();
        carregarFeed();
        carregarStories();
        migrarPublicacoesClube();
    });

})();
