(() => {
    const API = "https://projetoclubeflow.onrender.com/api/dashboard-clube";
    const $ = id => document.getElementById(id);
    const numero = valor => valor == null ? "—" : Number(valor).toLocaleString("pt-BR");
    const texto = (id, valor) => {
        const el = $(id);
        if (el) el.textContent = valor ?? "—";
    };

    function renderizarDestaque(atleta) {
        texto("nomeDestaque", atleta?.nome || "Nenhum destaque nesta semana");
        texto("posicaoDestaque", atleta?.posicao);
        texto("categoriaDestaque", atleta?.categoria);
        texto("nivelDestaque", atleta ? `Nível ${atleta.nivel}` : "—");
        texto("indiceDestaque", numero(atleta?.indice));
        texto("gols", numero(atleta?.gols));
        texto("assistencias", numero(atleta?.assistencias));
        const foto = $("fotoDestaque");
        if (foto) {
            const iniciais = String(atleta?.nome || "").trim().split(/\s+/)
                .filter(Boolean).slice(0, 2).map(p => p[0].toUpperCase()).join("") || "—";
            foto.textContent = iniciais;
            if (atleta?.fotoPerfil) {
                const base64 = atleta.fotoPerfil;
                const mime = base64.startsWith("iVBOR") ? "image/png"
                    : base64.startsWith("UklGR") ? "image/webp"
                    : base64.startsWith("R0lGOD") ? "image/gif" : "image/jpeg";
                const img = document.createElement("img");
                img.alt = `Foto de ${atleta.nome}`;
                img.style.cssText = "width:100%;height:100%;object-fit:cover;border-radius:50%";
                img.addEventListener("error", () => { foto.textContent = iniciais; }, {once:true});
                img.src = `data:${mime};base64,${base64}`;
                foto.replaceChildren(img);
            }
        }
        const link = $("linkDestaque");
        if (link) {
            if (atleta?.id != null) {
                link.href = `perfil-talento.html?id=${encodeURIComponent(atleta.id)}`;
                link.style.display = "";
            } else {
                link.removeAttribute("href");
                link.style.display = "none";
            }
        }
    }

    function renderizarRanking(lista) {
        const container = $("topAtletas");
        if (!container) return;
        container.replaceChildren();
        if (!lista.length) {
            const p = document.createElement("p");
            p.textContent = "Nenhum atleta cadastrado.";
            container.appendChild(p);
            return;
        }
        lista.forEach((atleta, i) => {
            const p = document.createElement("p");
            const rank = document.createElement("b");
            rank.style.color = "var(--primary-green)";
            rank.textContent = String(i + 1).padStart(2, "0");
            p.append(rank, document.createTextNode(` ${atleta.nome} · ${numero(atleta.xpTotal)} XP`));
            container.appendChild(p);
        });
    }

    async function carregarPainel() {
        const mensagem = $("mensagemDashboardClube");
        try {
            const resposta = await fetch(API, {
                credentials: "include",
                cache: "no-store",
                headers: {Accept: "application/json"}
            });
            if (!resposta.ok) throw new Error(`HTTP ${resposta.status}`);
            const dados = await resposta.json();
            if (!dados.sucesso) throw new Error(dados.mensagem || "Erro ao carregar painel.");
            texto("totalAtletas", numero(dados.totalAtletas));
            texto("novosTalentos", numero(dados.novosTalentos));
            texto("notaNovosTalentos", dados.cadastrosSemData > 0
                ? `Últimos 7 dias · ${numero(dados.cadastrosSemData)} sem data de cadastro`
                : "Últimos 7 dias");
            texto("destaques", numero(dados.destaques));
            texto("engajamento", Number(dados.engajamento || 0).toLocaleString("pt-BR", {maximumFractionDigits: 1}) + "%");
            renderizarDestaque(dados.atletaDestaque);
            const engajado = dados.maisEngajado;
            texto("nomeEngajado", engajado?.nome || "Sem atividade nesta semana");
            texto("xpEngajado", numero(engajado?.xpTotal));
            texto("curtidasEngajado", numero(engajado?.curtidas));
            renderizarRanking(dados.topAtletas || []);
            if (mensagem) mensagem.style.display = "none";
        } catch (erro) {
            console.error("Erro ao carregar painel do clube:", erro);
            if (mensagem) {
                mensagem.style.display = "";
                mensagem.textContent = "Não foi possível carregar os dados do painel.";
            }
            texto("topAtletas", "Ranking indisponível.");
        }
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", carregarPainel, {once:true});
    } else {
        carregarPainel();
    }
})();
