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

            const avatar = document.getElementById("perfil");
            if (avatar) {
                const iniciais = String(d.nome || "Atleta").trim().split(/\s+/)
                    .filter(Boolean).slice(0, 2).map(p => p[0].toUpperCase()).join("") || "AT";
                avatar.textContent = iniciais;
                const foto = d.fotoPerfil;
                if (typeof foto === "string" && foto) {
                    const img = document.createElement("img");
                    img.alt = `Foto de ${d.nome || "atleta"}`;
                    const mime = foto.startsWith("iVBOR") ? "image/png"
                        : foto.startsWith("UklGR") ? "image/webp" : "image/jpeg";
                    img.src = /^data:image\/(jpeg|png|webp);base64,/i.test(foto)
                        ? foto : `data:${mime};base64,${foto}`;
                    img.addEventListener("error", () => { avatar.textContent = iniciais; }, {once: true});
                    avatar.replaceChildren(img);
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