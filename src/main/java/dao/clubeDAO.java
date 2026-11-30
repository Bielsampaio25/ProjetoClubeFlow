package dao;

import connection.ConnectionFactory;
import java.sql.*;
import java.util.*;
import models.clubeModel;

public class clubeDAO {

    public boolean cadastroClube(clubeModel clube) {
        String sql = "INSERT INTO Clubes (nome_clube,cnpj,divisao,cidade,estado,email_corporativo,nome_responsavel,cargo,senha) VALUES (?,?,?,?,?,?,?,?,?)";
        try (Connection c = ConnectionFactory.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, clube.getNome());
            p.setString(2, clube.getCnpj());
            p.setString(3, clube.getDivisao());
            p.setString(4, clube.getCidade());
            p.setString(5, clube.getEstado());
            p.setString(6, clube.getEmail_corporativo());
            p.setString(7, clube.getNome_responsavel());
            p.setString(8, clube.getCargo());
            p.setString(9, clube.getSenha());
            p.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public Long buscarIdPorEmail(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return null;
        }
        try (Connection c = ConnectionFactory.getConnection(); PreparedStatement p = c.prepareStatement("SELECT id FROM Clubes WHERE email_corporativo=?")) {
            p.setString(1, email.trim());
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    return r.getLong(1);
                }
            }
        }
        return null;
    }

    public Map<String, Object> buscarDadosClubePorEmail(String email) throws SQLException {
        Map<String, Object> m = new HashMap<>();
        try (Connection c = ConnectionFactory.getConnection(); PreparedStatement p = c.prepareStatement("SELECT nome_clube,divisao,cidade,estado,email_corporativo,nome_responsavel,cargo FROM Clubes WHERE email_corporativo=?")) {
            p.setString(1, email);
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    m.put("nomeClube", r.getString("nome_clube"));
                    m.put("divisao", r.getString("divisao"));
                    m.put("cidade", r.getString("cidade"));
                    m.put("estado", r.getString("estado"));
                    m.put("email", r.getString("email_corporativo"));
                    m.put("responsavel", r.getString("nome_responsavel"));
                    m.put("cargo", r.getString("cargo"));
                }
            }
        }
        return m;
    }

    public Map<String, Object> buscarPerfilClubeCompleto(Long id) throws SQLException {
        Map<String, Object> d = new LinkedHashMap<>();
        String sql = "SELECT c.nome_clube,c.divisao,c.cidade,c.estado,c.email_corporativo,c.nome_responsavel,c.cargo,co.bio,(SELECT COUNT(DISTINCT o.atleta_destinatario_id) FROM oportunidade o WHERE o.clube_id=c.id AND o.atleta_destinatario_id IS NOT NULL) atletas_observados,(SELECT COUNT(*) FROM oportunidade o WHERE o.clube_id=c.id) oportunidades,(SELECT COUNT(*) FROM TimelinePublicacoes t WHERE t.autor_tipo='CLUBE' AND t.autor_id=c.id) publicacoes,(SELECT COUNT(*) FROM TimelineCurtidas l JOIN TimelinePublicacoes t ON t.id=l.publicacao_id WHERE t.autor_tipo='CLUBE' AND t.autor_id=c.id) curtidas,(SELECT COUNT(*) FROM TimelineComentarios cm JOIN TimelinePublicacoes t ON t.id=cm.publicacao_id WHERE t.autor_tipo='CLUBE' AND t.autor_id=c.id) comentarios FROM Clubes c LEFT JOIN ConfiguracoesClube co ON co.clube_id=c.id WHERE c.id=?";
        try (Connection c = ConnectionFactory.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, id);
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    d.put("nomeClube", r.getString("nome_clube"));
                    d.put("divisao", r.getString("divisao"));
                    d.put("cidade", r.getString("cidade"));
                    d.put("estado", r.getString("estado"));
                    d.put("email", r.getString("email_corporativo"));
                    d.put("responsavel", r.getString("nome_responsavel"));
                    d.put("cargo", r.getString("cargo"));
                    d.put("bio", r.getString("bio"));
                    d.put("numeroAtletas", r.getInt("atletas_observados"));
                    d.put("numeroOportunidades", r.getInt("oportunidades"));
                    d.put("numeroPublicacoes", r.getInt("publicacoes"));
                    d.put("numeroInteracoes", r.getInt("curtidas") + r.getInt("comentarios"));
                }
            }
        }
        return d;
    }
}
