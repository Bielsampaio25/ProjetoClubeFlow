
package dao;

import connection.ConnectionFactory;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import models.bancoTalentosModel;

public class bancoTalentosDAO {

    public List<bancoTalentosModel> listarTalentosComPontuacao() throws SQLException {

        String sql = """
            SELECT
                a.id AS atleta_id,
                a.nome,
                a.foto_perfil,
                EXTRACT(YEAR FROM AGE(CURRENT_DATE, a.data_nascimento)) AS idade,
                a.cidade,
                a.estado,
                a.posicao_principal,
                a.posicao_secundaria,
                a.pe_dominante,
                a.categoria,
                d.velocidade_maxima,
                d.precisao_passes,
                d.precisao_dribles,
                d.precisao_finalizacao,
                d.teste_cooper,
                d.distancia_alta_intensidade,
                d.dribles_totais,
                COALESCE(g.xp_total, 0) AS xp_total,
                COALESCE(g.nivel, 1) AS nivel
            FROM Atletas a
            LEFT JOIN GamificacaoAtletas g
                ON g.id_atleta = a.id
            LEFT JOIN Desempenho d
                ON d.id_atleta = a.id
            ORDER BY COALESCE(g.xp_total, 0) DESC, a.nome ASC
            """;

        List<bancoTalentosModel> lista = new ArrayList<>();

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                bancoTalentosModel t = new bancoTalentosModel();

                t.setAtletaId(rs.getLong("atleta_id"));
                t.setNome(rs.getString("nome"));

                byte[] foto = rs.getBytes("foto_perfil");

                t.setFotoUrl(
                    foto == null
                        ? null
                        : Base64.getEncoder().encodeToString(foto)
                );

                int idade = rs.getInt("idade");
                t.setIdade(rs.wasNull() ? null : idade);

                t.setCidade(rs.getString("cidade"));
                t.setEstado(rs.getString("estado"));
                t.setPosicao(rs.getString("posicao_principal"));
                t.setCategoria(rs.getString("categoria"));

                List<String> tags = new ArrayList<>();

                String posicaoSecundaria = rs.getString("posicao_secundaria");
                String peDominante = rs.getString("pe_dominante");

                if (posicaoSecundaria != null && !posicaoSecundaria.isBlank()) {
                    tags.add(posicaoSecundaria);
                }

                if (peDominante != null && !peDominante.isBlank()) {
                    tags.add("Pé " + peDominante);
                }

                if (rs.getBigDecimal("velocidade_maxima") != null) {
                    tags.add("Velocidade");
                }

                if (rs.getBigDecimal("precisao_passes") != null) {
                    tags.add("Passe");
                }

                if (rs.getBigDecimal("precisao_dribles") != null) {
                    tags.add("Drible");
                }

                if (rs.getBigDecimal("precisao_finalizacao") != null) {
                    tags.add("Finalização");
                }

                if (rs.getBigDecimal("teste_cooper") != null
                        || rs.getBigDecimal("distancia_alta_intensidade") != null) {
                    tags.add("Resistência");
                }

                if (rs.getInt("dribles_totais") > 0) {
                    tags.add("1x1");
                }

                t.setCaracteristicasTecnicas(String.join(" · ", tags));
                t.setXpTotal(rs.getLong("xp_total"));
                t.setNivelAtual(String.valueOf(rs.getInt("nivel")));
                t.setIndicadorEngajamento(BigDecimal.ZERO);

                lista.add(t);
            }
        }

        return lista;
    }

    public Map<String, Object> buscarPerfilTalento(int id) throws SQLException {

        Map<String, Object> m = new LinkedHashMap<>();

        String sql = """
            SELECT
                a.id,
                a.nome,
                a.foto_perfil,
                a.data_nascimento,
                a.cidade,
                a.estado,
                a.posicao_principal,
                a.posicao_secundaria,
                a.pe_dominante,
                a.altura,
                a.peso,
                a.categoria,
                a.nivel_atual,
                COALESCE(g.xp_total, 0) AS xp_total,
                COALESCE(g.nivel, 1) AS nivel,
                d.jogos,
                d.gols,
                d.assistencias,
                d.nota_media,
                d.velocidade_maxima,
                d.precisao_passes,
                d.precisao_dribles,
                d.precisao_finalizacao
            FROM Atletas a
            LEFT JOIN GamificacaoAtletas g
                ON g.id_atleta = a.id
            LEFT JOIN Desempenho d
                ON d.id_atleta = a.id
            WHERE a.id = ?
            """;

        try (Connection c = ConnectionFactory.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setInt(1, id);

            try (ResultSet r = p.executeQuery()) {

                if (r.next()) {

                    m.put("id", r.getInt("id"));
                    m.put("nome", r.getString("nome"));

                    byte[] foto = r.getBytes("foto_perfil");

                    m.put(
                        "fotoPerfil",
                        foto == null
                            ? null
                            : Base64.getEncoder().encodeToString(foto)
                    );

                    Date nascimento = r.getDate("data_nascimento");

                    m.put(
                        "idade",
                        nascimento == null
                            ? null
                            : Period.between(
                                nascimento.toLocalDate(),
                                LocalDate.now()
                            ).getYears()
                    );

                    m.put("cidade", r.getString("cidade"));
                    m.put("estado", r.getString("estado"));
                    m.put("posicao", r.getString("posicao_principal"));
                    m.put("posicaoSecundaria", r.getString("posicao_secundaria"));
                    m.put("peDominante", r.getString("pe_dominante"));
                    m.put("altura", r.getString("altura"));
                    m.put("peso", r.getString("peso"));
                    m.put("categoria", r.getString("categoria"));
                    m.put("nivelAtual", r.getString("nivel_atual"));

                    m.put("xp", r.getLong("xp_total"));
                    m.put("nivel", r.getInt("nivel"));

                    m.put("jogos", r.getInt("jogos"));
                    m.put("gols", r.getInt("gols"));
                    m.put("assistencias", r.getInt("assistencias"));
                    m.put("notaMedia", r.getBigDecimal("nota_media"));

                    m.put(
                        "velocidade",
                        r.getBigDecimal("velocidade_maxima")
                    );

                    m.put(
                        "precisaoPasses",
                        r.getBigDecimal("precisao_passes")
                    );

                    m.put(
                        "precisaoDribles",
                        r.getBigDecimal("precisao_dribles")
                    );

                    m.put(
                        "precisaoFinalizacao",
                        r.getBigDecimal("precisao_finalizacao")
                    );
                }
            }
        }

        return m;
    }

    public List<String> listarValoresDistintos(String coluna) throws SQLException {

        String col = switch (coluna) {
            case "estado" -> "estado";
            case "cidade" -> "cidade";
            case "posicao" -> "posicao_principal";
            case "categoria" -> "categoria";
            default -> throw new IllegalArgumentException("Filtro inválido.");
        };

        String sql = "SELECT DISTINCT " + col + " FROM Atletas "
                + "WHERE " + col + " IS NOT NULL "
                + "AND TRIM(CAST(" + col + " AS TEXT)) <> '' "
                + "ORDER BY " + col;

        List<String> valores = new ArrayList<>();

        try (Connection c = ConnectionFactory.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet r = p.executeQuery()) {

            while (r.next()) {
                valores.add(r.getString(1));
            }
        }

        return valores;
    }
}