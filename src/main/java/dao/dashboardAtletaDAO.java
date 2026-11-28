package dao;

import connection.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class dashboardAtletaDAO {

    public Map<String, Object> buscarDados(String email) throws SQLException {
        Map<String, Object> dados = new LinkedHashMap<>();

        String sql = "SELECT a.id, a.nome, a.posicao_principal, a.categoria, "
                + "COALESCE(d.gols, NULL) AS gols, "
                + "COALESCE(d.assistencias, NULL) AS assistencias, "
                + "COALESCE(d.jogos, NULL) AS jogos, "
                + "COALESCE(d.nota_media, NULL) AS nota_media, "
                + "COALESCE(d.sequencia_jogos, NULL) AS sequencia_jogos, "
                + "COALESCE(g.xp_total, 0) AS xp_total, "
                + "COALESCE(g.nivel, 1) AS nivel "
                + "FROM Atletas a "
                + "LEFT JOIN Desempenho d ON d.id_atleta = a.id "
                + "LEFT JOIN GamificacaoAtletas g ON g.id_atleta = a.id "
                + "WHERE a.email = ? LIMIT 1";

        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                int xp = rs.getInt("xp_total");
                int nivel = rs.getInt("nivel");
                int xpNoNivel = xp % 1000;
                Object nota = rs.getObject("nota_media");

                dados.put("sucesso", true);
                dados.put("nome", rs.getString("nome"));
                dados.put("posicao", rs.getString("posicao_principal"));
                dados.put("categoria", rs.getString("categoria"));
                dados.put("gols", rs.getObject("gols"));
                dados.put("assistencias", rs.getObject("assistencias"));
                dados.put("jogos", rs.getObject("jogos"));
                dados.put("notaMedia", nota);
                dados.put("indice", nota == null ? null : Math.round(rs.getDouble("nota_media") * 10));
                dados.put("sequencia", rs.getObject("sequencia_jogos"));
                dados.put("xpTotal", xp);
                dados.put("nivel", nivel);
                dados.put("xpNivel", xpNoNivel);
                dados.put("xpRestante", 1000 - xpNoNivel);
                dados.put("porcentagemXP", xpNoNivel / 10);
            }
        }

        String sqlConvites = "SELECT COUNT(*) FROM inscricao_oportunidade io "
                + "INNER JOIN oportunidade o ON o.id = io.oportunidade_id "
                + "WHERE io.atleta_id = ? AND o.atleta_destinatario_id = ? "
                + "AND io.status_resposta_proposta = 'PENDENTE' "
                + "AND o.status_oportunidade = 'ABERTA'";

        try (Connection con = ConnectionFactory.getConnection();
             PreparedStatement ps = con.prepareStatement(sqlConvites)) {
            Object atletaId;
            try (PreparedStatement psAtleta = con.prepareStatement(
                    "SELECT id FROM Atletas WHERE email = ?")) {
                psAtleta.setString(1, email);
                try (ResultSet rs = psAtleta.executeQuery()) {
                    if (!rs.next()) return null;
                    atletaId = rs.getLong(1);
                }
            }

            ps.setLong(1, (Long) atletaId);
            ps.setLong(2, (Long) atletaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) dados.put("oportunidades", rs.getInt(1));
            }
        }

        return dados;
    }
}

