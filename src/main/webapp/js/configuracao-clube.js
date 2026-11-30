const API_CONFIG_URL = "../api/clube/configuracoes";
let estadoAtualConfig = {};

document.addEventListener("DOMContentLoaded", () => {
  configurarEventos();
  carregarConfiguracoes();
  carregarUsuarios();
});

function configurarEventos() {
  document.getElementById("formUsuarioClube")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const payload = { nomeUsuario: document.getElementById("novoUsuarioNome").value.trim(), email: document.getElementById("novoUsuarioEmail").value.trim(), nivelAcesso: document.getElementById("novoUsuarioNivel").value };
    if (!payload.nomeUsuario || !payload.email) return;
    try { const resp = await fetch(API_CONFIG_URL, { method: "POST", headers: { "Content-Type": "application/json;charset=UTF-8" }, body: JSON.stringify(payload) }); const dados = await resp.json(); if (!resp.ok) { mostrarFeedback("aviso", dados.mensagem || "Não foi possível adicionar usuário."); return; } e.target.reset(); mostrarFeedback("sucesso", "Usuário adicionado ao clube."); carregarUsuarios(); } catch (err) { mostrarFeedback("erro", "Falha ao adicionar usuário."); }
  });

  document.getElementById("formInfoClube").addEventListener("submit", async (e) => {
    e.preventDefault();
    const nome = document.getElementById("nomeClube").value.trim();
    const responsavel = document.getElementById("responsavelClube").value.trim();
    const cidade = document.getElementById("cidadeClube").value.trim();
    const estado = document.getElementById("estadoClube").value.trim();
    const bio = document.getElementById("bioClube").value.trim();

    if (!nome || !responsavel || !cidade || !estado) {
      mostrarFeedback("aviso", "Preencha todos os campos obrigatórios: Nome, Responsável, Cidade e Estado.");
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

  document.querySelectorAll(".switch input[type='checkbox']").forEach((chk) => {
    chk.addEventListener("change", () => {
      atualizarRotuloToggle(chk);
    });
  });

  document.getElementById("btnSalvarNotificacoes").addEventListener("click", async () => {
    await salvarConfiguracao({
      ...estadoAtualConfig,
      notifNovosTalentos: document.getElementById("notifNovosTalentos").checked,
      notifNovosInteresses: document.getElementById("notifNovosInteresses").checked,
      notifNovosSeguidores: document.getElementById("notifNovosSeguidores").checked,
      notifNovasMensagens: document.getElementById("notifNovasMensagens").checked
    });
  });

  document.getElementById("btnSalvarPrivacidade").addEventListener("click", async () => {
    await salvarConfiguracao({
      ...estadoAtualConfig,
      visibilidadePerfil: document.getElementById("visibilidadePerfil").value,
      exibirDadosContato: document.getElementById("exibirDadosContato").checked,
      permitirMensagensExternas: document.getElementById("permitirMensagensExternas").checked,
      permitirPedidosSeguidor: document.getElementById("permitirPedidosSeguidor").checked,
      autenticacaoDoisFatores: document.getElementById("autenticacaoDoisFatores").checked
    });
  });

  document.getElementById("formNovoUsuario").addEventListener("submit", async (e) => {
    e.preventDefault();
    const nomeUsuario = document.getElementById("nomeUsuarioClube").value.trim();
    const email = document.getElementById("emailUsuarioClube").value.trim();
    const nivelAcesso = document.getElementById("nivelAcessoUsuario").value;

    if (!nomeUsuario || !email) {
      mostrarFeedback("aviso", "Informe nome e e-mail para adicionar o usuário.");
      return;
    }

    const payload = {
      nomeUsuario,
      email,
      nivelAcesso,
      podeEditarInfo: document.getElementById("permInfo").checked,
      podeGerenciarUsuarios: document.getElementById("permUsuarios").checked,
      podeGerenciarNotificacoes: document.getElementById("permNotif").checked,
      podeGerenciarPrivacidade: document.getElementById("permPriv").checked
    };

    try {
      const resp = await fetch(API_CONFIG_URL, {
        method: "POST",
        headers: { "Content-Type": "application/json;charset=UTF-8" },
        body: JSON.stringify(payload)
      });
      const dados = await resp.json();

      if (!resp.ok) {
        mostrarFeedback("erro", dados.mensagem || "Erro ao adicionar usuário.");
        return;
      }

      document.getElementById("formNovoUsuario").reset();
      document.getElementById("permNotif").checked = true;
      mostrarFeedback("sucesso", "Usuário vinculado ao clube com sucesso.");
      carregarUsuarios();
    } catch (err) {
      mostrarFeedback("erro", "Falha de comunicação ao adicionar usuário.");
    }
  });
}

async function carregarConfiguracoes() {
  try {
    const resp = await fetch(API_CONFIG_URL);
    if (resp.status === 401) {
      window.location.href = "login.html";
      return;
    }

    const cfg = await resp.json();
    if (!resp.ok) {
      mostrarFeedback("erro", cfg.mensagem || "Erro ao carregar configurações.");
      return;
    }

    estadoAtualConfig = cfg;
    preencherFormulario(cfg);
  } catch (err) {
    mostrarFeedback("erro", "Falha ao carregar dados do clube.");
  }
}

function preencherFormulario(cfg) {
  document.getElementById("nomeClube").value = cfg.nome || "";
  document.getElementById("responsavelClube").value = cfg.responsavel || "";
  const topResponsavel = document.getElementById("responsavelAccount");
  if (topResponsavel) topResponsavel.textContent = cfg.responsavel || "";
  const topNome = document.getElementById("nomeClubeAccount");
  if (topNome) { const noTexto = Array.from(topNome.childNodes).find(n => n.nodeType === Node.TEXT_NODE); if (noTexto) noTexto.nodeValue = (cfg.nome || "") + " "; else topNome.insertBefore(document.createTextNode((cfg.nome || "") + " "), topNome.firstChild); }
  document.getElementById("cidadeClube").value = cfg.cidade || "";
  document.getElementById("estadoClube").value = cfg.estado || "";
  document.getElementById("bioClube").value = cfg.bio || "";

  setToggle("notifNovosTalentos", cfg.notifNovosTalentos !== false);
  setToggle("notifNovosInteresses", cfg.notifNovosInteresses !== false);
  setToggle("notifNovosSeguidores", cfg.notifNovosSeguidores !== false);
  setToggle("notifNovasMensagens", cfg.notifNovasMensagens !== false);

  document.getElementById("visibilidadePerfil").value = cfg.visibilidadePerfil || "PUBLICO";
  document.getElementById("exibirDadosContato").checked = cfg.exibirDadosContato !== false;
  document.getElementById("permitirMensagensExternas").checked = cfg.permitirMensagensExternas !== false;
  document.getElementById("permitirPedidosSeguidor").checked = cfg.permitirPedidosSeguidor !== false;
  document.getElementById("autenticacaoDoisFatores").checked = Boolean(cfg.autenticacaoDoisFatores);
}

function setToggle(id, ativo) {
  const el = document.getElementById(id);
  el.checked = ativo;
  atualizarRotuloToggle(el);
}

function atualizarRotuloToggle(checkbox) {
  const span = document.querySelector(`.estado-texto[data-target="${checkbox.id}"]`);
  if (span) {
    span.textContent = checkbox.checked ? "Ativado" : "Desativado";
  }
}

async function salvarConfiguracao(payload) {
  try {
    const resp = await fetch(API_CONFIG_URL, {
      method: "PUT",
      headers: { "Content-Type": "application/json;charset=UTF-8" },
      body: JSON.stringify(payload)
    });
    const dados = await resp.json();

    if (!resp.ok) {
      mostrarFeedback(resp.status === 400 ? "aviso" : "erro", dados.mensagem || "Falha ao salvar.");
      return;
    }

    estadoAtualConfig = payload;
    mostrarFeedback("sucesso", dados.mensagem || "Alterações salvas com sucesso.");
  } catch (err) {
    mostrarFeedback("erro", "Erro de rede ao salvar configurações.");
  }
}

async function carregarUsuarios() {
  const container = document.getElementById("listaUsuariosClube");
  try {
    const resp = await fetch(`${API_CONFIG_URL}?recurso=usuarios`);
    if (resp.status === 401) return;
    const usuarios = await resp.json();

    if (!Array.isArray(usuarios) || usuarios.length === 0) {
      container.innerHTML = "<p>Nenhum usuário adicional cadastrado ainda.</p>";
      return;
    }

    container.innerHTML = usuarios.map((u) => {
      const isPrincipal = u.nivelAcesso === "RESPONSAVEL_PRINCIPAL";
      return `
        <div class="card-usuario">
          <div>
            <strong>${escapeHtml(u.nomeUsuario)}</strong> (${escapeHtml(u.email)})
            <p>Nível: <strong>${escapeHtml(u.nivelAcesso)}</strong> ${isPrincipal ? "— Responsável Principal" : ""}</p>
            <p>Permissões:
              ${u.podeEditarInfo ? "Info " : ""}
              ${u.podeGerenciarUsuarios ? "Usuários " : ""}
              ${u.podeGerenciarNotificacoes ? "Notificações " : ""}
              ${u.podeGerenciarPrivacidade ? "Privacidade" : ""}
            </p>
          </div>
          ${!isPrincipal ? `<button type="button" onclick="removerUsuarioClube(${u.id})">Remover</button>` : ""}
        </div>
      `;
    }).join("");
  } catch (err) {
    container.innerHTML = "<p>Erro ao carregar usuários do clube.</p>";
  }
}

async function removerUsuarioClube(usuarioId) {
  try {
    const resp = await fetch(`${API_CONFIG_URL}?usuarioId=${encodeURIComponent(usuarioId)}`, {
      method: "DELETE"
    });
    const dados = await resp.json();
    if (!resp.ok) {
      mostrarFeedback("erro", dados.mensagem || "Não foi possível remover o usuário.");
      return;
    }
    mostrarFeedback("sucesso", dados.mensagem || "Usuário removido.");
    carregarUsuarios();
  } catch (err) {
    mostrarFeedback("erro", "Erro ao remover usuário.");
  }
}

function mostrarFeedback(tipo, mensagem) {
  const banner = document.getElementById("feedbackBanner");
  banner.className = `feedback-banner feedback-${tipo}`;
  banner.textContent = mensagem;
}

function escapeHtml(texto) {
  if (texto === null || texto === undefined) return "";
  return String(texto)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}


