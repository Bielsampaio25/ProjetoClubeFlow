package dao;

import connection.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class dashboardClubeDAO {

    private static final String ATIVIDADE = """
        WITH eventos AS (
            SELECT autor_id AS id_atleta FROM TimelinePublicacoes
            WHERE autor_tipo = 'ATLETA'
              AND data_publicacao >= CURRENT_TIMESTAMP - INTERVAL '7 days'
            UNION ALL
            SELECT ator_id AS id_atleta FROM TimelineComentarios
            WHERE ator_tipo = 'ATLETA'
              AND data_comentario >= CURRENT_TIMESTAMP - INTERVAL '7 days'
        ), atividade AS (
            SELECT id_atleta, COUNT(*) AS acoes FROM eventos GROUP BY id_atleta
        )
        """;

    public Map<String, Object> buscarDados() throws SQLException {
        Map<String, Object> dados = new LinkedHashMap<>();
        try (Connection c = ConnectionFactory.getConnection()) {
            dados.put("sucesso", true);
            carregarIndicadores(c, dados);
            dados.put("atletaDestaque", buscarDestaque(c));
            dados.put("maisEngajado", buscarMaisEngajado(c));
            dados.put("topAtletas", buscarTopAtletas(c));
        }
        return dados;
    }

    private void carregarIndicadores(Connection c, Map<String, Object> dados) throws SQLException {
        String sql = ATIVIDADE + """
            SELECT COUNT(*) AS total,
                   COUNT(*) FILTER (WHERE a.data_cadastro >= CURRENT_TIMESTAMP - INTERVAL '7 days') AS novos,
                   COUNT(*) FILTER (WHERE a.data_cadastro IS NULL) AS sem_data,
                   COUNT(*) FILTER (WHERE t.id_atleta IS NOT NULL) AS ativos,
                   COUNT(*) FILTER (WHERE EXISTS (
                       SELECT 1 FROM HistoricoGamificacao h
                       WHERE h.id_atleta = a.id AND h.xp_ganho > 0
                         AND h.data_evento >= CURRENT_TIMESTAMP - INTERVAL '7 days'
                   )) AS destaques
            FROM Atletas a
            LEFT JOIN atividade t ON t.id_atleta = a.id
            """;
        try (PreparedStatement p = c.prepareStatement(sql); ResultSet r = p.executeQuery()) {
            if (r.next()) {
                long total = r.getLong("total");
                long ativos = r.getLong("ativos");
                dados.put("totalAtletas", total);
                dados.put("novosTalentos", r.getLong("novos"));
                dados.put("cadastrosSemData", r.getLong("sem_data"));
                dados.put("destaques", r.getLong("destaques"));
                dados.put("engajamento", total == 0 ? 0.0 : 100.0 * ativos / total);
            }
        }
    }

    private Map<String, Object> buscarDestaque(Connection c) throws SQLException {
        String sql = """
            WITH xp_semana AS (
                SELECT id_atleta, SUM(xp_ganho) AS xp
                FROM HistoricoGamificacao
                WHERE data_evento >= CURRENT_TIMESTAMP - INTERVAL '7 days'
                GROUP BY id_atleta
                HAVING SUM(xp_ganho) > 0
            )
            SELECT a.id, a.nome, a.posicao_principal, a.categoria, a.foto_perfil,
                   COALESCE(g.nivel, 1) AS nivel,
                   d.nota_media, d.gols, d.assistencias, s.xp AS xp_semana
            FROM xp_semana s
            JOIN Atletas a ON a.id = s.id_atleta
            LEFT JOIN GamificacaoAtletas g ON g.id_atleta = a.id
            LEFT JOIN Desempenho d ON d.id_atleta = a.id
            ORDER BY s.xp DESC, a.nome ASC, a.id ASC
            LIMIT 1
            """;
        try (PreparedStatement p = c.prepareStatement(sql); ResultSet r = p.executeQuery()) {
            if (!r.next()) return null;
            Map<String, Object> atleta = new LinkedHashMap<>();
            atleta.put("id", r.getLong("id"));
            atleta.put("nome", r.getString("nome"));
            atleta.put("posicao", r.getString("posicao_principal"));
            atleta.put("categoria", r.getString("categoria"));
            atleta.put("nivel", r.getInt("nivel"));
            atleta.put("xpSemana", r.getLong("xp_semana"));
            Object nota = r.getObject("nota_media");
            atleta.put("indice", nota == null ? null : Math.round(r.getDouble("nota_media") * 10));
            atleta.put("gols", r.getObject("gols"));
            atleta.put("assistencias", r.getObject("assistencias"));
            byte[] foto = r.getBytes("foto_perfil");
            atleta.put("fotoPerfil", foto == null || foto.length == 0 ? null : Base64.getEncoder().encodeToString(foto));
            return atleta;
        }
    }

    private Map<String, Object> buscarMaisEngajado(Connection c) throws SQLException {
        String sql = ATIVIDADE + """
            SELECT a.id, a.nome, t.acoes, COALESCE(g.xp_total, 0) AS xp_total,
                   (SELECT COUNT(*) FROM TimelineCurtidas l
                    JOIN TimelinePublicacoes p ON p.id = l.publicacao_id
                    WHERE p.autor_tipo = 'ATLETA' AND p.autor_id = a.id) AS curtidas
            FROM atividade t
            JOIN Atletas a ON a.id = t.id_atleta
            LEFT JOIN GamificacaoAtletas g ON g.id_atleta = a.id
            ORDER BY t.acoes DESC, curtidas DESC, xp_total DESC, a.nome ASC, a.id ASC
            LIMIT 1
            """;
        try (PreparedStatement p = c.prepareStatement(sql); ResultSet r = p.executeQuery()) {
            if (!r.next()) return null;
            return Map.of("id", r.getLong("id"), "nome", r.getString("nome"),
                    "acoes", r.getLong("acoes"), "xpTotal", r.getLong("xp_total"),
                    "curtidas", r.getLong("curtidas"));
        }
    }

    private List<Map<String, Object>> buscarTopAtletas(Connection c) throws SQLException {
        String sql = """
            SELECT a.id, a.nome, COALESCE(g.xp_total, 0) AS xp_total
            FROM Atletas a
            LEFT JOIN GamificacaoAtletas g ON g.id_atleta = a.id
            ORDER BY xp_total DESC, a.nome ASC, a.id ASC
            LIMIT 3
            """;
        List<Map<String, Object>> lista = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement(sql); ResultSet r = p.executeQuery()) {
            while (r.next()) {
                lista.add(Map.of("id", r.getLong("id"), "nome", r.getString("nome"),
                        "xpTotal", r.getLong("xp_total")));
            }
        }
        return lista;
    }
}
