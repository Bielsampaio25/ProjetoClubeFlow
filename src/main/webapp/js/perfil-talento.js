
(() => {
    const id = new URLSearchParams(location.search).get("id");
    const API = "https://projetoclubeflow.onrender.com/api/clube/banco-talentos";

    const set = (key, val) => {
        const el = document.getElementById(key);

        if (el) {
            el.textContent = val ?? "—";
        }
    };

    const esc = s => String(s ?? "").replace(/[&<>"']/g, c => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    }[c]));

    document.addEventListener("DOMContentLoaded", async () => {
        if (!id) return;

        try {
            const r = await fetch(`${API}?acao=perfil&id=${encodeURIComponent(id)}`, {
                credentials: "include",
                cache: "no-store"
            });

            const d = await r.json();

            if (!r.ok) {
                throw new Error(d.mensagem);
            }

            set("nome", d.nome);
            set("posicao", d.posicao);
            set("categoria", d.categoria);

            set("estado", [d.cidade, d.estado]
                .filter(Boolean)
                .join(" · ")
            );

            set("idade", d.idade == null
                ? "Idade não informada"
                : `${d.idade} anos`
            );

            set("altura", d.altura
                ? `${d.altura} m`
                : "Altura não informada"
            );

            set("peso", d.peso
                ? `${d.peso} kg`
                : "Peso não informado"
            );

            set("peDominante", d.peDominante
                ? `Pé ${d.peDominante}`
                : "Pé dominante não informado"
            );

            set("nivel", d.nivel);

            set("XP", Number(d.xp || 0)
                .toLocaleString("pt-BR")
            );

            set("jogos", d.jogos || 0);
            set("gols", d.gols || 0);

            set(
                "textoEstatisticas",
                `${d.gols || 0} gols · ${d.assistencias || 0} assistências · nota ${d.notaMedia ?? "—"}`
            );

            const img = d.fotoPerfil;

            if (img) {
                const el = document.getElementById("perfil");

                if (el) {
                    el.innerHTML = `
                        <img
                            alt="Foto de ${esc(d.nome)}"
                            src="data:image/jpeg;base64,${esc(img)}"
                            style="width:100%;height:100%;object-fit:cover;border-radius:50%"
                        >
                    `;
                }
            }

            const tags = [];

            if (d.posicaoSecundaria) {
                tags.push(d.posicaoSecundaria);
            }

            if (d.velocidade) {
                tags.push("Velocidade");
            }

            if (d.precisaoPasses != null) {
                tags.push("Passe");
            }

            if (d.precisaoDribles != null) {
                tags.push("Drible");
            }

            if (d.precisaoFinalizacao != null) {
                tags.push("Finalização");
            }

            const cont = document.getElementById("caracteristicasTecnicas");

            if (cont) {
                cont.innerHTML = tags.length
                    ? tags.map(t => `
                        <span class="tag lime">
                            ${esc(t)}
                        </span>
                    `).join("")
                    : `
                        <span class="tag">
                            Dados técnicos não cadastrados
                        </span>
                    `;
            }

            const info = document.getElementById("infoPerfilTalento");

            if (info) {
                info.textContent = [
                    d.posicao,
                    d.categoria,
                    d.cidade,
                    d.estado
                ].filter(Boolean).join(" · ");
            }

        } catch (e) {
            console.error("Erro ao carregar perfil de atleta:", e);
        }
    });
})();