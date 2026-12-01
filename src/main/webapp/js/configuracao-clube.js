
const API_CONFIG_URL = "https://projetoclubeflow.onrender.com/api/clube/configuracoes";

let estadoAtualConfig = {};

function fetchConfig(url, opcoes = {}) {
    return fetch(url, {
        ...opcoes,
        credentials: "include",
        cache: "no-store"
    });
}

document.addEventListener("DOMContentLoaded", () => {
    configurarEventos();
    carregarConfiguracoes();
    carregarUsuarios();
});

function configurarEventos() {
    document.getElementById("formUsuarioClube")?.addEventListener("submit", async (e) => {
        e.preventDefault();

        const payload = {
            nomeUsuario: document.getElementById("novoUsuarioNome").value.trim(),
            email: document.getElementById("novoUsuarioEmail").value.trim(),
            nivelAcesso: document.getElementById("novoUsuarioNivel").value
        };

        if (!payload.nomeUsuario || !payload.email) {
            mostrarFeedback("aviso", "Informe o nome e o e-mail do usuário.");
            return;
        }

        try {
            const resp = await fetchConfig(API_CONFIG_URL, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json;charset=UTF-8"
                },
                body: JSON.stringify(payload)
            });

            const dados = await resp.json();

            if (!resp.ok) {
                mostrarFeedback(
                    "aviso",
                    dados.mensagem || "Não foi possível adicionar usuário."
                );
                return;
            }

            e.target.reset();

            mostrarFeedback("sucesso", "Usuário adicionado ao clube.");

            await carregarUsuarios();

        } catch (err) {
            console.error("Erro ao adicionar usuário:", err);
            mostrarFeedback("erro", "Falha ao adicionar usuário.");
        }
    });

    document.getElementById("formInfoClube")?.addEventListener("submit", async (e) => {
        e.preventDefault();

        const nome = document.getElementById("nomeClube").value.trim();
        const responsavel = document.getElementById("responsavelClube").value.trim();
        const cidade = document.getElementById("cidadeClube").value.trim();
        const estado = document.getElementById("estadoClube").value.trim();
        const bio = document.getElementById("bioClube").value.trim();

        if (!nome || !responsavel || !cidade || !estado) {
            mostrarFeedback(
                "aviso",
                "Preencha todos os campos obrigatórios: Nome, Responsável, Cidade e Estado."
            );
            return;
        }

        await salvarConfiguracao({
            ...estadoAtualConfig,
            nome,
            responsavel,
            cidade,
            estado,
            bio
        });
    });

    document.querySelectorAll(".switch input[type='checkbox'], .switch-row input[type='checkbox']").forEach(chk => {
        chk.addEventListener("change", () => {
            atualizarRotuloToggle(chk);
        });
    });

    document.getElementById("btnSalvarNotificacoes")?.addEventListener("click", async () => {
        await salvarConfiguracao({
            ...estadoAtualConfig,
            notifNovosTalentos: document.getElementById("notifNovosTalentos").checked,
            notifNovosInteresses: document.getElementById("notifNovosInteresses").checked,
            notifNovosSeguidores: document.getElementById("notifNovosSeguidores").checked,
            notifNovasMensagens: document.getElementById("notifNovasMensagens").checked
        });
    });

    document.getElementById("btnSalvarPrivacidade")?.addEventListener("click", async () => {
        await salvarConfiguracao({
            ...estadoAtualConfig,
            visibilidadePerfil: document.getElementById("visibilidadePerfil").value,
            exibirDadosContato: document.getElementById("exibirDadosContato").checked,
            permitirMensagensExternas: document.getElementById("permitirMensagensExternas").checked,
            permitirPedidosSeguidor: document.getElementById("permitirPedidosSeguidor").checked,
            autenticacaoDoisFatores: document.getElementById("autenticacaoDoisFatores").checked
        });
    });
}

async function carregarConfiguracoes() {
    try {
        const resp = await fetchConfig(API_CONFIG_URL);

        if (resp.status === 401) {
            window.location.href = "login.html";
            return;
        }

        const cfg = await resp.json();

        if (!resp.ok) {
            mostrarFeedback(
                "erro",
                cfg.mensagem || "Erro ao carregar configurações."
            );
            return;
        }

        estadoAtualConfig = cfg;

        preencherFormulario(cfg);

        console.log("Configurações do clube carregadas:", cfg);

    } catch (err) {
        console.error("Erro ao carregar configurações:", err);

        mostrarFeedback(
            "erro",
            "Falha ao carregar dados do clube."
        );
    }
}

function preencherFormulario(cfg) {
    definirValor("nomeClube", cfg.nome);
    definirValor("responsavelClube", cfg.responsavel);
    definirValor("cidadeClube", cfg.cidade);
    definirValor("estadoClube", cfg.estado);
    definirValor("bioClube", cfg.bio);

    const topResponsavel = document.getElementById("responsavelAccount");

    if (topResponsavel) {
        topResponsavel.textContent = cfg.responsavel || "";
    }

    const topNome = document.getElementById("nomeClubeAccount");

    if (topNome) {
        const noTexto = Array.from(topNome.childNodes)
            .find(n => n.nodeType === Node.TEXT_NODE);

        if (noTexto) {
            noTexto.nodeValue = (cfg.nome || "") + " ";
        } else {
            topNome.insertBefore(
                document.createTextNode((cfg.nome || "") + " "),
                topNome.firstChild
            );
        }
    }

    setToggle("notifNovosTalentos", cfg.notifNovosTalentos !== false);
    setToggle("notifNovosInteresses", cfg.notifNovosInteresses !== false);
    setToggle("notifNovosSeguidores", cfg.notifNovosSeguidores !== false);
    setToggle("notifNovasMensagens", cfg.notifNovasMensagens !== false);

    definirValor(
        "visibilidadePerfil",
        cfg.visibilidadePerfil || "PUBLICO"
    );

    setToggle("exibirDadosContato", cfg.exibirDadosContato !== false);
    setToggle("permitirMensagensExternas", cfg.permitirMensagensExternas !== false);
    setToggle("permitirPedidosSeguidor", cfg.permitirPedidosSeguidor !== false);
    setToggle("autenticacaoDoisFatores", Boolean(cfg.autenticacaoDoisFatores));
}

function definirValor(id, valor) {
    const elemento = document.getElementById(id);

    if (elemento) {
        elemento.value = valor ?? "";
    }
}

function setToggle(id, ativo) {
    const el = document.getElementById(id);

    if (!el) return;

    el.checked = ativo;

    atualizarRotuloToggle(el);
}

function atualizarRotuloToggle(checkbox) {
    if (!checkbox) return;

    const span = document.querySelector(
        `.estado-texto[data-target="${checkbox.id}"]`
    );

    if (span) {
        span.textContent = checkbox.checked
            ? "Ativado"
            : "Desativado";
    }
}

async function salvarConfiguracao(payload) {
    try {
        if (!estadoAtualConfig.nome) {
            mostrarFeedback(
                "aviso",
                "As configurações do clube ainda não foram carregadas."
            );
            return;
        }

        const resp = await fetchConfig(API_CONFIG_URL, {
            method: "PUT",
            headers: {
                "Content-Type": "application/json;charset=UTF-8"
            },
            body: JSON.stringify(payload)
        });

        const dados = await resp.json();

        if (!resp.ok) {
            mostrarFeedback(
                resp.status === 400 ? "aviso" : "erro",
                dados.mensagem || "Falha ao salvar."
            );
            return;
        }

        estadoAtualConfig = payload;

        mostrarFeedback(
            "sucesso",
            dados.mensagem || "Alterações salvas com sucesso."
        );

        console.log("Configurações salvas com sucesso.");

    } catch (err) {
        console.error("Erro ao salvar configurações:", err);

        mostrarFeedback(
            "erro",
            "Erro de rede ao salvar configurações."
        );
    }
}

async function carregarUsuarios() {
    const container = document.getElementById("listaUsuariosClube");

    if (!container) return;

    container.innerHTML = "<p>Carregando usuários...</p>";

    try {
        const resp = await fetchConfig(
            `${API_CONFIG_URL}?recurso=usuarios`
        );

        if (resp.status === 401) {
            container.innerHTML = "<p>Sessão não autenticada.</p>";
            return;
        }

        const usuarios = await resp.json();

        if (!resp.ok) {
            throw new Error(
                usuarios.mensagem || `HTTP ${resp.status}`
            );
        }

        if (!Array.isArray(usuarios) || usuarios.length === 0) {
            container.innerHTML = `
                <p>Nenhum usuário adicional cadastrado ainda.</p>
            `;
            return;
        }

        container.innerHTML = usuarios.map(u => {
            const isPrincipal =
                u.nivelAcesso === "RESPONSAVEL_PRINCIPAL";

            return `
                <div class="card-usuario">
                    <div>
                        <strong>${escapeHtml(u.nomeUsuario)}</strong>
                        (${escapeHtml(u.email)})

                        <p>
                            Nível:
                            <strong>${escapeHtml(u.nivelAcesso)}</strong>
                            ${isPrincipal ? "— Responsável Principal" : ""}
                        </p>

                        <p>
                            Permissões:
                            ${u.podeEditarInfo ? "Info " : ""}
                            ${u.podeGerenciarUsuarios ? "Usuários " : ""}
                            ${u.podeGerenciarNotificacoes ? "Notificações " : ""}
                            ${u.podeGerenciarPrivacidade ? "Privacidade" : ""}
                        </p>
                    </div>

                    ${!isPrincipal ? `
                        <button
                            type="button"
                            class="btn-remover-usuario"
                            data-usuario-id="${escapeHtml(u.id)}"
                        >
                            Remover
                        </button>
                    ` : ""}
                </div>
            `;
        }).join("");

        container.querySelectorAll(".btn-remover-usuario").forEach(botao => {
            botao.addEventListener("click", () => {
                removerUsuarioClube(botao.dataset.usuarioId);
            });
        });

        console.log("Usuários do clube carregados:", usuarios);

    } catch (err) {
        console.error("Erro ao carregar usuários:", err);

        container.innerHTML = `
            <p>Erro ao carregar usuários do clube.</p>
        `;
    }
}

async function removerUsuarioClube(usuarioId) {
    if (!usuarioId) return;

    if (!confirm("Deseja realmente remover este usuário do clube?")) {
        return;
    }

    try {
        const resp = await fetchConfig(
            `${API_CONFIG_URL}?usuarioId=${encodeURIComponent(usuarioId)}`,
            {
                method: "DELETE"
            }
        );

        const dados = await resp.json();

        if (!resp.ok) {
            mostrarFeedback(
                "erro",
                dados.mensagem || "Não foi possível remover o usuário."
            );
            return;
        }

        mostrarFeedback(
            "sucesso",
            dados.mensagem || "Usuário removido."
        );

        await carregarUsuarios();

    } catch (err) {
        console.error("Erro ao remover usuário:", err);

        mostrarFeedback(
            "erro",
            "Erro ao remover usuário."
        );
    }
}

function mostrarFeedback(tipo, mensagem) {
    const banner = document.getElementById("feedbackBanner");

    if (!banner) return;

    banner.className = `feedback-banner feedback-${tipo}`;
    banner.textContent = mensagem;
}

function escapeHtml(texto) {
    if (texto === null || texto === undefined) return "";

    return String(texto)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}