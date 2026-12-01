
(() => {
    const API = "https://projetoclubeflow.onrender.com/api/clube/banco-talentos";

    const ids = {
        estado: "estado",
        cidade: "cidade",
        posicao: "posicao",
        categoria: "categoria",
        idade: "idade",
        atributo: "atributo"
    };

    const $ = id => document.getElementById(id);

    const esc = s => String(s ?? "").replace(
        /[&<>"']/g,
        c => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        }[c])
    );

    async function requisitar(url) {
        const resposta = await fetch(url, {
            method: "GET",
            credentials: "include",
            cache: "no-store",
            headers: {
                Accept: "application/json"
            }
        });

        const texto = await resposta.text();

        let dados;

        try {
            dados = JSON.parse(texto);
        } catch (erro) {
            console.error("Resposta inválida do servidor:", texto);
            throw new Error(`Resposta inválida (HTTP ${resposta.status}).`);
        }

        if (!resposta.ok || dados?.sucesso === false) {
            throw new Error(
                dados?.mensagem || `Erro HTTP ${resposta.status}`
            );
        }

        return dados;
    }

    async function filtros() {
        try {
            const dados = await requisitar(`${API}?acao=filtros`);

            const campos = [
                ["estado", "estados"],
                ["cidade", "cidades"],
                ["posicao", "posicoes"],
                ["categoria", "categorias"]
            ];

            for (const [id, chave] of campos) {

                const campo = $(id);

                if (!campo) continue;

                const valorAtual = campo.value;

                const valores = Array.isArray(dados[chave])
                    ? dados[chave]
                    : [];

                if (campo.tagName === "SELECT") {

                    campo.replaceChildren(
                        new Option("Todas", "")
                    );

                    valores.forEach(valor => {
                        campo.appendChild(
                            new Option(valor, valor)
                        );
                    });

                    campo.value = valores.includes(valorAtual)
                        ? valorAtual
                        : "";

                } else if (campo.tagName === "INPUT") {

                    const listaId = `${id}Sugestoes`;

                    let lista = $(listaId);

                    if (!lista) {
                        lista = document.createElement("datalist");
                        lista.id = listaId;
                        campo.after(lista);
                    }

                    lista.replaceChildren();

                    valores.forEach(valor => {

                        const opcao = document.createElement("option");
                        opcao.value = valor;

                        lista.appendChild(opcao);
                    });

                    campo.setAttribute("list", listaId);
                }
            }

        } catch (erro) {
            console.error("Erro ao carregar filtros:", erro);
        }
    }

    function iniciais(nome) {
        return String(nome || "Atleta")
            .trim()
            .split(/\s+/)
            .filter(Boolean)
            .slice(0, 2)
            .map(parte => parte.charAt(0).toUpperCase())
            .join("") || "AT";
    }

    function converterFoto(foto) {
        if (!foto) return null;

        if (typeof foto === "string") {

            const valor = foto.trim();

            if (!valor) return null;

            if (
                valor.startsWith("data:image/") ||
                valor.startsWith("https://") ||
                valor.startsWith("http://")
            ) {
                return valor;
            }

            const base64 = valor.replace(/\s/g, "");

            let mime = "image/jpeg";

            if (base64.startsWith("iVBOR")) {
                mime = "image/png";

            } else if (base64.startsWith("UklGR")) {
                mime = "image/webp";

            } else if (base64.startsWith("R0lGOD")) {
                mime = "image/gif";
            }

            return `data:${mime};base64,${base64}`;
        }

        return null;
    }

    function render(lista, total) {

        if ($("totalTalentos")) {
            $("totalTalentos").textContent = total;
        }

        const box = $("listaTalentos");

        if (!box) return;

        if (!lista.length) {

            box.innerHTML = `
                <div class="notice">
                    Nenhum atleta encontrado com os filtros selecionados.
                </div>
            `;

            return;
        }

        box.innerHTML = lista.map(a => {

            const fotoUrl = converterFoto(a.fotoUrl);

            const foto = fotoUrl
                ? `<img
                        class="talent-photo"
                        src="${esc(fotoUrl)}"
                        alt="Foto de ${esc(a.nome)}"
                        loading="lazy"
                    >`
                : `<div class="talent-avatar">
                        ${esc(a.iniciais || iniciais(a.nome))}
                    </div>`;

            const compatibilidade = Math.max(
                0,
                Math.min(
                    100,
                    Number(a.percentualCompatibilidade ?? 0) || 0
                )
            );

            return `
                <article class="card talent">

                    <div class="talent-avatar-wrap">
                        ${foto}
                    </div>

                    <div class="talent-info">

                        <h3>${esc(a.nome)}</h3>

                        <p>
                            ${esc(a.posicao || "Posição não informada")}
                            ·
                            ${esc(a.categoria || "Categoria não informada")}
                            <br>

                            📍 ${esc(a.cidade || "—")},
                            ${esc(a.estado || "—")}
                            ·
                            ${esc(a.idade ?? "—")} anos
                        </p>

                        <p class="tag lime">
                            ${esc(
                                a.caracteristicasTecnicas ||
                                "Dados técnicos não cadastrados"
                            )}
                        </p>

                        <div class="talent-stats">

                            <span>
                                XP ${Number(a.xpTotal || 0).toLocaleString("pt-BR")}
                            </span>

                            <span>
                                Nível ${esc(a.nivelAtual || "1")}
                            </span>

                        </div>

                    </div>

                    <div class="talent-score">

                        <div class="score">
                            ${compatibilidade}
                        </div>

                        <small>Compatibilidade</small>

                        <a
                            class="btn"
                            href="perfil-talento.html?id=${encodeURIComponent(a.atletaId)}"
                        >
                            Ver perfil
                        </a>

                    </div>

                </article>
            `;

        }).join("");

        box.querySelectorAll(".talent-photo").forEach(imagem => {

            imagem.addEventListener("error", () => {

                const avatar = document.createElement("div");

                avatar.className = "talent-avatar";

                const nome = imagem.closest(".talent")
                    ?.querySelector("h3")?.textContent;

                avatar.textContent = iniciais(nome);

                imagem.replaceWith(avatar);

            }, { once: true });
        });
    }

    async function buscar() {

        const params = new URLSearchParams();

        for (const id of Object.keys(ids)) {

            const campo = $(id);

            if (!campo || id === "idade") continue;

            const valor = String(campo.value || "").trim();

            if (valor) {
                params.set(id, valor);
            }
        }

        const idade = $("idade");

        if (idade && idade.value && Number(idade.value) < 40) {

            params.set("idadeMin", "10");
            params.set("idadeMax", idade.value);
        }

        const atributos = [
            ...document.querySelectorAll(
                "input[name=caracteristicas]:checked"
            )
        ].map(campo => campo.value);

        if (atributos.length) {
            params.set("atributo", atributos.join(","));
        }

        const status = $("statusTalentos");
        const lista = $("listaTalentos");
        const botao = $("btnAplicarFiltros");

        try {

            if (botao) botao.disabled = true;

            if (status) {
                status.textContent = "Buscando atletas...";
            }

            const query = params.toString();

            const url = query
                ? `${API}?${query}`
                : API;

            const dados = await requisitar(url);

            const talentos = Array.isArray(dados.talentos)
                ? dados.talentos
                : [];

            const total = dados.total ?? talentos.length;

            render(talentos, total);

            if (status) {
                status.textContent =
                    `${total} atletas encontrados · ordenados por relevância`;
            }

        } catch (erro) {

            if (status) {
                status.textContent =
                    "Não foi possível carregar atletas.";
            }

            if (lista) {
                lista.innerHTML = `
                    <div class="notice">
                        Erro ao consultar banco de talentos.
                    </div>
                `;
            }

            if ($("totalTalentos")) {
                $("totalTalentos").textContent = "—";
            }

            console.error("Erro ao buscar atletas:", erro);

        } finally {

            if (botao) botao.disabled = false;
        }
    }

    function limparFiltros() {

        for (const id of Object.keys(ids)) {

            const campo = $(id);

            if (!campo || id === "idade") continue;

            campo.value = "";
        }

        if ($("idade")) {
            $("idade").value = 40;
        }

        document.querySelectorAll(
            "input[name=caracteristicas]"
        ).forEach(campo => {
            campo.checked = false;
        });

        buscar();
    }

    async function iniciar() {

        $("btnAplicarFiltros")?.addEventListener(
            "click",
            buscar
        );

        $("btnLimparFiltros")?.addEventListener(
            "click",
            limparFiltros
        );

        $("idade")?.addEventListener(
            "change",
            buscar
        );

        await filtros();
        await buscar();
    }

    if (document.readyState === "loading") {

        document.addEventListener(
            "DOMContentLoaded",
            iniciar,
            { once: true }
        );

    } else {
        iniciar();
    }
})();
