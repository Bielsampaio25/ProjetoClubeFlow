package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import connection.ConnectionFactory;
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
        String sql = "SELECT c.nome_clube,c.cnpj,c.divisao,c.cidade,c.estado,c.email_corporativo,c.nome_responsavel,c.cargo,c.foto_perfil,co.bio,(SELECT COUNT(DISTINCT o.atleta_destinatario_id) FROM oportunidade o WHERE o.clube_id=c.id AND o.atleta_destinatario_id IS NOT NULL) atletas_observados,(SELECT COUNT(*) FROM oportunidade o WHERE o.clube_id=c.id) oportunidades,(SELECT COUNT(*) FROM TimelinePublicacoes t WHERE t.autor_tipo='CLUBE' AND t.autor_id=c.id) publicacoes,(SELECT COUNT(*) FROM TimelineCurtidas l JOIN TimelinePublicacoes t ON t.id=l.publicacao_id WHERE t.autor_tipo='CLUBE' AND t.autor_id=c.id) curtidas,(SELECT COUNT(*) FROM TimelineComentarios cm JOIN TimelinePublicacoes t ON t.id=cm.publicacao_id WHERE t.autor_tipo='CLUBE' AND t.autor_id=c.id) comentarios FROM Clubes c LEFT JOIN ConfiguracoesClube co ON co.clube_id=c.id WHERE c.id=?";
        try (Connection c = ConnectionFactory.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, id);
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    d.put("nomeClube", r.getString("nome_clube"));
                    d.put("cnpj", r.getString("cnpj"));
                    d.put("divisao", r.getString("divisao"));
                    d.put("cidade", r.getString("cidade"));
                    d.put("estado", r.getString("estado"));
                    d.put("email", r.getString("email_corporativo"));
                    d.put("responsavel", r.getString("nome_responsavel"));
                    d.put("cargo", r.getString("cargo"));
                    d.put("bio", r.getString("bio"));
                    byte[] foto = r.getBytes("foto_perfil");
                    if (foto != null && foto.length > 0) {
                        String base64 = Base64.getEncoder().encodeToString(foto);
                        String mime = base64.startsWith("iVBOR") ? "image/png" : "image/jpeg";
                        d.put("fotoPerfil", "data:" + mime + ";base64," + base64);
                    } else {
                        d.put("fotoPerfil", null);
                    }
                    d.put("numeroAtletas", r.getInt("atletas_observados"));
                    d.put("numeroOportunidades", r.getInt("oportunidades"));
                    d.put("numeroPublicacoes", r.getInt("publicacoes"));
                    d.put("numeroInteracoes", r.getInt("curtidas") + r.getInt("comentarios"));
                }
            }
        }
        return d;
    }
    public boolean atualizarPerfilClube(long clubeId, String nome, String divisao,
            String cidade, String estado, String responsavel, String cargo,
            String bio, byte[] fotoPerfil) throws SQLException {

        String atualizarClube = "UPDATE Clubes SET nome_clube=?, divisao=?, "
                + "cidade=?, estado=?, nome_responsavel=?, cargo=?, foto_perfil=COALESCE(?, foto_perfil) WHERE id=?";
        // Altera somente a bio, preservando as preferências existentes.
        String atualizarBio = "UPDATE ConfiguracoesClube SET bio=? WHERE clube_id=?";
        String inserirBio = "INSERT INTO ConfiguracoesClube (clube_id, bio, prefs_json) "
                + "VALUES (?, ?, '{}')";

        try (Connection conn = ConnectionFactory.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement stmt = conn.prepareStatement(atualizarClube)) {
                    stmt.setString(1, nome);
                    stmt.setString(2, divisao);
                    stmt.setString(3, cidade);
                    stmt.setString(4, estado);
                    stmt.setString(5, responsavel);
                    stmt.setString(6, cargo);
                    if (fotoPerfil != null) stmt.setBytes(7, fotoPerfil);
                    else stmt.setNull(7, Types.BINARY);
                    stmt.setLong(8, clubeId);
                    if (stmt.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
                }
                int atualizadas;
                try (PreparedStatement stmt = conn.prepareStatement(atualizarBio)) {
                    stmt.setString(1, bio);
                    stmt.setLong(2, clubeId);
                    atualizadas = stmt.executeUpdate();
                }
                if (atualizadas == 0) {
                    try (PreparedStatement stmt = conn.prepareStatement(inserirBio)) {
                        stmt.setLong(1, clubeId);
                        stmt.setString(2, bio);
                        stmt.executeUpdate();
                    }
                }
                conn.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }
}