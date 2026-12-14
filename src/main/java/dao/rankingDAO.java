package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import connection.ConnectionFactory;
import models.rankingAtletaModel;

public class rankingDAO {

    public List<rankingAtletaModel> consultarRanking(Long clubeId, boolean apenasDoClube, String categoria, String posicao, int limite, int offset) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT a.id atleta_id,a.nome nome_atleta,a.categoria, a.posicao_principal posicao, COALESCE(g.xp_total,0) xp_total,COALESCE(g.nivel,1) nivel_atual FROM Atletas a LEFT JOIN GamificacaoAtletas g ON g.id_atleta=a.id WHERE 1=1 ");
        List<Object> ps = new ArrayList<>();
        if (apenasDoClube) {
            sql.append("AND a.id IN (SELECT DISTINCT o.atleta_destinatario_id FROM oportunidade o WHERE o.clube_id=? AND o.atleta_destinatario_id IS NOT NULL) ");
            ps.add(clubeId);
        }
        if (categoria != null && !categoria.isBlank() && !"TODAS".equalsIgnoreCase(categoria)) {
            sql.append("AND LOWER(a.categoria)=LOWER(?) ");
            ps.add(categoria);
        }
        if (posicao != null && !posicao.isBlank() && !"TODAS".equalsIgnoreCase(posicao)) {
            sql.append("AND LOWER(a.posicao_principal)=LOWER(?) ");
            ps.add(posicao);
        }
        sql.append("ORDER BY xp_total DESC, a.nome ASC, a.id ASC LIMIT ? OFFSET ?");
        ps.add(limite);
        ps.add(offset);
        List<rankingAtletaModel> out = new ArrayList<>();
        try (Connection c = ConnectionFactory.getConnection(); PreparedStatement p = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < ps.size(); i++) {
                p.setObject(i + 1, ps.get(i));
            }
            try (ResultSet r = p.executeQuery()) {
                int rank = offset + 1;
                while (r.next()) {
                    rankingAtletaModel m = new rankingAtletaModel();
                    m.setColocacao(rank++);
                    m.setAtletaId(r.getLong("atleta_id"));
                    m.setNomeAtleta(r.getString("nome_atleta"));
                    m.setCategoria(r.getString("categoria"));
                    m.setPosicao(r.getString("posicao"));
                    m.setXpTotal(r.getLong("xp_total"));
                    m.setNivelAtual(String.valueOf(r.getInt("nivel_atual")));
                    m.setIndicadorEngajamento(null);
                    out.add(m);
                }
            }
        }
        return out;
    }

    public List<String> listarCategoriasDisponiveis() throws SQLException {
        return distinct("categoria");
    }

    public List<String> listarPosicoesDisponiveis() throws SQLException {
        return distinct("posicao_principal");
    }

    private List<String> distinct(String col) throws SQLException {
        List<String> l = new ArrayList<>();
        String sql = "SELECT DISTINCT " + col + " FROM Atletas WHERE " + col + " IS NOT NULL AND TRIM(" + col + ")<>'' ORDER BY " + col;
        try (Connection c = ConnectionFactory.getConnection(); PreparedStatement p = c.prepareStatement(sql); ResultSet r = p.executeQuery()) {
            while (r.next()) {
                l.add(r.getString(1));
            }
        }
        return l;
    }
}
