const API_RANKING_URL = "../api/clube/ranking";

let offsetRanking = 0;
const paginaRanking = 100;
let estadoFiltro = {
  tipo: "GERAL",
  categoria: "TODAS",
  posicao: "TODAS"
};

document.addEventListener("DOMContentLoaded", () => {
  configurarEventos();
  document.getElementById("rankingAnterior").onclick = () => { offsetRanking = Math.max(0,offsetRanking-paginaRanking); carregarRanking(false); };
  document.getElementById("rankingProximo").onclick = () => { offsetRanking += paginaRanking; carregarRanking(false); };
  carregarOpcoesFiltros();
  carregarRanking(false);
});

function configurarEventos() {
  document.querySelectorAll(".filtro-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".filtro-btn").forEach((b) => b.classList.remove("ativo"));
      btn.classList.add("ativo");
      estadoFiltro.tipo = btn.dataset.tipo;

      if (estadoFiltro.tipo === "GERAL") {
        estadoFiltro.categoria = "TODAS";
        estadoFiltro.posicao = "TODAS";
        document.getElementById("selectCategoria").value = "TODAS";
        document.getElementById("selectPosicao").value = "TODAS";
      }

      offsetRanking = 0;
      carregarRanking(false);
    });
  });

  document.getElementById("selectCategoria").addEventListener("change", (e) => {
    estadoFiltro.categoria = e.target.value;
    if (estadoFiltro.categoria !== "TODAS" && estadoFiltro.tipo === "GERAL") {
      selecionarAba("POR_CATEGORIA");
    }
    offsetRanking = 0;
    carregarRanking(false);
  });

  document.getElementById("selectPosicao").addEventListener("change", (e) => {
    estadoFiltro.posicao = e.target.value;
    if (estadoFiltro.posicao !== "TODAS" && estadoFiltro.tipo === "GERAL") {
      selecionarAba("POR_POSICAO");
    }
    offsetRanking = 0;
    carregarRanking(false);
  });

  document.getElementById("btnAtualizarRanking").addEventListener("click", () => {
    carregarRanking(true);
  });
}

function selecionarAba(tipo) {
  estadoFiltro.tipo = tipo;
  document.querySelectorAll(".filtro-btn").forEach((btn) => {
    btn.classList.toggle("ativo", btn.dataset.tipo === tipo);
  });
}

async function carregarOpcoesFiltros() {
  try {
    const resp = await fetch(`${API_RANKING_URL}?acao=filtros`);
    if (!resp.ok) return;
    const dados = await resp.json();

    const selCat = document.getElementById("selectCategoria");
    (dados.categorias || []).forEach((cat) => {
      const opt = document.createElement("option");
      opt.value = cat;
      opt.textContent = cat;
      selCat.appendChild(opt);
    });

    const selPos = document.getElementById("selectPosicao");
    (dados.posicoes || []).forEach((pos) => {
      const opt = document.createElement("option");
      opt.value = pos;
      opt.textContent = pos;
      selPos.appendChild(opt);
    });
  } catch (err) {
    // Mantém opções padrão caso não haja opções adicionais cadastradas
  }
}

async function carregarRanking(exibirConfirmacaoAtualizacao) {
  const tbody = document.getElementById("corpoRanking");
  mostrarStatus("info", "Carregando classificação oficial da gamificação...");
  tbody.innerHTML = `<tr><td colspan="7">Carregando dados...</td></tr>`;

  const params = new URLSearchParams({
    tipo: estadoFiltro.tipo,
    categoria: estadoFiltro.categoria,
    posicao: estadoFiltro.posicao,
    limite: String(paginaRanking), offset: String(offsetRanking)
  });

  try {
    const resp = await fetch(`${API_RANKING_URL}?${params.toString()}`);
    if (resp.status === 401) {
      window.location.href = "login.html";
      return;
    }

    const dados = await resp.json();
    if (!resp.ok || !dados.sucesso) {
      mostrarStatus("erro", dados.mensagem || "Erro de integração ao recuperar os dados da gamificação.");
      tbody.innerHTML = `<tr><td colspan="7">Não foi possível carregar o ranking.</td></tr>`;
      return;
    }

    const atletas = dados.atletas || [];
    document.getElementById("paginacaoRanking").hidden = dados.top10 === true;
    document.getElementById("rankingAnterior").disabled = offsetRanking === 0;
    document.getElementById("rankingProximo").disabled = atletas.length < paginaRanking;
    if (atletas.length === 0) {
      mostrarStatus("info", "Nenhum atleta encontrado para os filtros selecionados.");
      tbody.innerHTML = `<tr><td colspan="7">Sem resultados para os critérios atuais.</td></tr>`;
      return;
    }

    tbody.innerHTML = atletas.map((atleta) => {
      const colocacaoFormatada = String(atleta.colocacao).padStart(2, "0");
      const ident = atleta.identificacaoAtleta ? ` (${escapeHtml(atleta.identificacaoAtleta)})` : "";
      const engaj = atleta.indicadorEngajamento !== undefined && atleta.indicadorEngajamento !== null
        ? `${Number(atleta.indicadorEngajamento).toFixed(1)}%`
        : "—";

      return `
        <tr>
          <td><strong>${colocacaoFormatada}</strong></td>
          <td>${escapeHtml(atleta.nomeAtleta)}${ident}</td>
          <td>${escapeHtml(atleta.categoria || "—")}</td>
          <td>${escapeHtml(atleta.posicao || "—")}</td>
          <td><strong>${Number(atleta.xpTotal || 0)} XP</strong></td>
          <td>${escapeHtml(atleta.nivelAtual || "—")}</td>
          <td>${escapeHtml(engaj)}</td>
        </tr>
      `;
    }).join("");

    if (exibirConfirmacaoAtualizacao) {
      mostrarStatus("sucesso", "Dados atualizados com sucesso a partir da gamificação.");
    } else {
      ocultarStatus();
    }
  } catch (err) {
    mostrarStatus("erro", "Erro de integração: falha na comunicação com o módulo de gamificação.");
    tbody.innerHTML = `<tr><td colspan="7">Falha ao exibir a classificação.</td></tr>`;
  }
}

function mostrarStatus(tipo, mensagem) {
  const banner = document.getElementById("statusMensagem");
  banner.className = `status-banner status-${tipo}`;
  banner.textContent = mensagem;
}

function ocultarStatus() {
  const banner = document.getElementById("statusMensagem");
  banner.className = "status-banner oculto";
  banner.textContent = "";
}

function escapeHtml(texto) {
  if (texto === null || texto === undefined) return "";
  return String(texto)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}