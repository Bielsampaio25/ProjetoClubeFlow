(() => {
    const API = "../api/clube/banco-talentos";
    const ids = {estado: "estado", cidade: "cidade", posicao: "posicao", categoria: "categoria", idade: "idade", atributo: "atributo"};
    const $ = id => document.getElementById(id);
    const esc = s => String(s ?? "").replace(/[&<>"']/g, c => ({"&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;"}[c]));
    function option(sel, label = "Todas") {
        sel.innerHTML = `<option value="">${label}</option>`;
    }
    async function filtros() {
        try {
            const r = await fetch(`${API}?acao=filtros`);
            if (!r.ok)
                return;
            const d = await r.json();
            for (const [id, key] of [["estado", "estados"], ["cidade", "cidades"], ["posicao", "posicoes"], ["categoria", "categorias"]]) {
                const s = $(id), v = s.value; option(s);
                (d[key] || []).forEach(x => s.add(new Option(x, x)));
                s.value = v;
            }
        } catch (e) {
            console.error(e);
        }
    }
    function render(lista, total) {
        if ($("totalTalentos"))
            $("totalTalentos").textContent = total;
        const box = $("listaTalentos");
        if (!lista.length) {
            box.innerHTML = '<div class="notice">Nenhum atleta encontrado com os filtros selecionados.</div>';
            return;
        }
        box.innerHTML = lista.map(a => {
            const foto = a.fotoUrl ? `<img class="talent-photo" src="data:image/jpeg;base64,${a.fotoUrl}" alt="Foto de ${esc(a.nome)}">` : `<div class="talent-avatar">${esc(a.iniciais || "AT")}</div>`;
            return `<article class="card talent"><div class="talent-avatar-wrap">${foto}</div><div class="talent-info"><h3>${esc(a.nome)}</h3><p>${esc(a.posicao || "Posição não informada")} · ${esc(a.categoria || "Categoria não informada")}<br>📍 ${esc(a.cidade || "—")}, ${esc(a.estado || "—")} · ${esc(a.idade ?? "—")} anos</p><p class="tag lime">${esc(a.caracteristicasTecnicas || "Dados técnicos não cadastrados")}</p><div class="talent-stats"><span>XP ${Number(a.xpTotal || 0).toLocaleString("pt-BR")}</span><span>Nível ${esc(a.nivelAtual || "1")}</span></div></div><div class="talent-score"><div class="score">${Number(a.percentualCompatibilidade || a.scoreRelevancia || 0)}</div><small>Compatibilidade</small><a class="btn" href="perfil-talento.html?id=${encodeURIComponent(a.atletaId)}">Ver perfil</a></div></article>`;
        }).join("");
    }
    async function buscar() {
        const params = new URLSearchParams();
        for (const id of Object.keys(ids)) {
            const e = $(id); if (!e)
                continue;
            const v = id === "idade" ? e.value : e.value.trim();
            if (id !== "idade" && v)
                params.set(id, v);
        }
        const r = $("idade");
        if (r && r.value && Number(r.value) < 40) {
            params.set("idadeMin", "10");
            params.set("idadeMax", r.value);
        }
        const atributos = [...document.querySelectorAll("input[name=caracteristicas]:checked")].map(x => x.value);
        if (atributos.length)
            params.set("atributo", atributos.join(","));
        try {
            $("statusTalentos").textContent = "Buscando atletas...";
            const resp = await fetch(`${API}?${params}`);
            const data = await resp.json();
            if (!resp.ok || !data.sucesso)
                throw Error(data.mensagem || "Falha na consulta");
            render(data.talentos || [], data.total || 0);
            $("statusTalentos").textContent = `${data.total || 0} atletas encontrados · ordenados por relevância`;
        } catch (e) {
            $("statusTalentos").textContent = "Não foi possível carregar atletas.";
            $("listaTalentos").innerHTML = '<div class="notice">Erro ao consultar banco de talentos.</div>';
            console.error(e);
        }
    }
    document.addEventListener("DOMContentLoaded", () => {
        filtros();
        buscar();
        $("btnAplicarFiltros")?.addEventListener("click", buscar);
        $("btnLimparFiltros")?.addEventListener("click", () => {
            for (const id of Object.keys(ids))
                if ($(id))
                    $(id).value = ""; $("idade").value = 40;
            document.querySelectorAll("input[name=caracteristicas]").forEach(x => x.checked = false);
            buscar();
        });
        $("idade")?.addEventListener("change", buscar);
    });
})();

