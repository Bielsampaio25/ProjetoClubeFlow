const API_ATLETA_CONFIG_URL = "../api/atleta/configuracoes";
let estadoConfigAtleta = {};

document.addEventListener("DOMContentLoaded", () => {
  configurarEventos();
  carregarConfiguracoesAtleta();
});

function configurarEventos() {
  document.getElementById("formDadosAtleta").addEventListener("submit", async (e) => {
    e.preventDefault();

    const nome = document.getElementById("nomeAtleta").value.trim();
    const email = document.getElementById("emailAtleta").value.trim();
    const telefone = document.getElementById("telefoneAtleta").value.trim();
    const posicao = document.getElementById("posicaoAtleta").value.trim();
    const cidade = document.getElementById("cidadeAtleta").value.trim();
    const estado = document.getElementById("estadoAtleta").value.trim();
    const bio = document.getElementById("bioAtleta").value.trim();

    if (!nome || !email || !posicao || !cidade || !estado) {
      mostrarFeedback("aviso", "Preencha os campos obrigatórios: Nome, E-mail, Posição, Cidade e Estado.");
      return;
    }

    await salvarConfiguracoesAtleta({
      ...estadoConfigAtleta,
      nome,
      email,
      telefone,
      posicao,
      cidade,
      estado,
      bio
    });
  });

  document.querySelectorAll(".switch input[type='checkbox']").forEach((chk) => {
    chk.addEventListener("change", () => atualizarRotuloToggle(chk));
  });

  document.getElementById("btnSalvarNotificacoes").addEventListener("click", async () => {
    await salvarConfiguracoesAtleta({
      ...estadoConfigAtleta,
      notifNovasOportunidades: document.getElementById("notifNovasOportunidades").checked,
      notifAtualizacaoCandidatura: document.getElementById("notifAtualizacaoCandidatura").checked,
      notifNovosSeguidores: document.getElementById("notifNovosSeguidores").checked,
      notifNovasMensagens: document.getElementById("notifNovasMensagens").checked
    });
  });

  document.getElementById("btnSalvarPrivacidade").addEventListener("click", async () => {
    await salvarConfiguracoesAtleta({
      ...estadoConfigAtleta,
      visibilidadePerfil: document.getElementById("visibilidadePerfil").value,
      exibirContatoClubes: document.getElementById("exibirContatoClubes").checked,
      permitirMensagensClubes: document.getElementById("permitirMensagensClubes").checked,
      autenticacaoDoisFatores: document.getElementById("autenticacaoDoisFatores").checked
    });
  });
}

async function carregarConfiguracoesAtleta() {
  try {
    const resp = await fetch(API_ATLETA_CONFIG_URL);
    if (resp.status === 401) {
      window.location.href = "login.html";
      return;
    }

    const cfg = await resp.json();
    if (!resp.ok) {
      mostrarFeedback("erro", cfg.mensagem || "Erro ao carregar configurações.");
      return;
    }

    estadoConfigAtleta = cfg;
    preencherFormulario(cfg);
  } catch (err) {
    mostrarFeedback("erro", "Falha de comunicação ao carregar dados do atleta.");
  }
}

function preencherFormulario(cfg) {
  document.getElementById("nomeAtleta").value = cfg.nome || "";
  document.getElementById("emailAtleta").value = cfg.email || "";
  document.getElementById("telefoneAtleta").value = cfg.telefone || "";
  document.getElementById("posicaoAtleta").value = cfg.posicao || "";
  document.getElementById("cidadeAtleta").value = cfg.cidade || "";
  document.getElementById("estadoAtleta").value = cfg.estado || "";
  document.getElementById("bioAtleta").value = cfg.bio || "";

  setToggle("notifNovasOportunidades", cfg.notifNovasOportunidades !== false);
  setToggle("notifAtualizacaoCandidatura", cfg.notifAtualizacaoCandidatura !== false);
  setToggle("notifNovosSeguidores", cfg.notifNovosSeguidores !== false);
  setToggle("notifNovasMensagens", cfg.notifNovasMensagens !== false);

  document.getElementById("visibilidadePerfil").value = cfg.visibilidadePerfil || "PUBLICO";
  document.getElementById("exibirContatoClubes").checked = cfg.exibirContatoClubes !== false;
  document.getElementById("permitirMensagensClubes").checked = cfg.permitirMensagensClubes !== false;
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

async function salvarConfiguracoesAtleta(payload) {
  try {
    const resp = await fetch(API_ATLETA_CONFIG_URL, {
      method: "PUT",
      headers: { "Content-Type": "application/json;charset=UTF-8" },
      body: JSON.stringify(payload)
    });
    const dados = await resp.json();

    if (!resp.ok) {
      mostrarFeedback(resp.status === 400 ? "aviso" : "erro", dados.mensagem || "Erro ao salvar.");
      return;
    }

    estadoConfigAtleta = payload;
    mostrarFeedback("sucesso", dados.mensagem || "Configurações salvas com sucesso.");
  } catch (err) {
    mostrarFeedback("erro", "Erro de rede ao salvar configurações.");
  }
}

function mostrarFeedback(tipo, mensagem) {
  const banner = document.getElementById("feedbackBanner");
  banner.className = `feedback-banner feedback-${tipo}`;
  banner.textContent = mensagem;
}

