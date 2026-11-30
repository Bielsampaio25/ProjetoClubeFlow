package dao;

import connection.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import models.usuarioClubeModel;

public class usuarioClubeDAO {

    public List<usuarioClubeModel> listarPorClubeId(Long clubeId) throws SQLException {
        String sql = "SELECT * FROM usuario_clube WHERE clube_id = ? "
                + "ORDER BY CASE WHEN nivel_acesso = 'RESPONSAVEL_PRINCIPAL' THEN 0 ELSE 1 END, nome_usuario ASC";

        List<usuarioClubeModel> lista = new ArrayList<>();
        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, clubeId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    public Long adicionarUsuario(usuarioClubeModel usuario) throws SQLException {
        String sql = "INSERT INTO usuario_clube ("
                + "clube_id, nome_usuario, email, nivel_acesso, "
                + "pode_editar_info, pode_gerenciar_usuarios, pode_gerenciar_notificacoes, "
                + "pode_gerenciar_privacidade, ativo"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setLong(1, usuario.getClubeId());
            stmt.setString(2, usuario.getNomeUsuario());
            stmt.setString(3, usuario.getEmail());
            stmt.setString(4, usuario.getNivelAcesso());
            stmt.setBoolean(5, usuario.isPodeEditarInfo());
            stmt.setBoolean(6, usuario.isPodeGerenciarUsuarios());
            stmt.setBoolean(7, usuario.isPodeGerenciarNotificacoes());
            stmt.setBoolean(8, usuario.isPodeGerenciarPrivacidade());
            stmt.setBoolean(9, usuario.isAtivo());

            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    Long id = keys.getLong(1);
                    usuario.setId(id);
                    return id;
                }
            }
        }
        return null;
    }

    public boolean atualizarPermissoes(usuarioClubeModel usuario) throws SQLException {
        String sql = "UPDATE usuario_clube SET "
                + "nivel_acesso = ?, "
                + "pode_editar_info = ?, "
                + "pode_gerenciar_usuarios = ?, "
                + "pode_gerenciar_notificacoes = ?, "
                + "pode_gerenciar_privacidade = ?, "
                + "ativo = ? "
                + "WHERE id = ? AND clube_id = ?";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, usuario.getNivelAcesso());
            stmt.setBoolean(2, usuario.isPodeEditarInfo());
            stmt.setBoolean(3, usuario.isPodeGerenciarUsuarios());
            stmt.setBoolean(4, usuario.isPodeGerenciarNotificacoes());
            stmt.setBoolean(5, usuario.isPodeGerenciarPrivacidade());
            stmt.setBoolean(6, usuario.isAtivo());
            stmt.setLong(7, usuario.getId());
            stmt.setLong(8, usuario.getClubeId());

            return stmt.executeUpdate() > 0;
        }
    }

    public boolean removerUsuario(Long usuarioId, Long clubeId) throws SQLException {
        String sql = "DELETE FROM usuario_clube WHERE id = ? AND clube_id = ? "
                + "AND nivel_acesso <> 'RESPONSAVEL_PRINCIPAL'";

        try (Connection conn = ConnectionFactory.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, usuarioId);
            stmt.setLong(2, clubeId);
            return stmt.executeUpdate() > 0;
        }
    }

    private usuarioClubeModel mapear(ResultSet rs) throws SQLException {
        usuarioClubeModel u = new usuarioClubeModel();
        u.setId(rs.getLong("id"));
        u.setClubeId(rs.getLong("clube_id"));
        u.setNomeUsuario(rs.getString("nome_usuario"));
        u.setEmail(rs.getString("email"));
        u.setNivelAcesso(rs.getString("nivel_acesso"));
        u.setPodeEditarInfo(rs.getBoolean("pode_editar_info"));
        u.setPodeGerenciarUsuarios(rs.getBoolean("pode_gerenciar_usuarios"));
        u.setPodeGerenciarNotificacoes(rs.getBoolean("pode_gerenciar_notificacoes"));
        u.setPodeGerenciarPrivacidade(rs.getBoolean("pode_gerenciar_privacidade"));
        u.setAtivo(rs.getBoolean("ativo"));
        return u;
    }
}