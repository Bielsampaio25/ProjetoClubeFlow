package dao;

import connection.ConnectionFactory;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import models.configuracaoAtletaModel;

public class configuracaoAtletaDAO {
    private final Gson gson = new Gson();
    private final Type mapType = new TypeToken<Map<String, Object>>() {}.getType();

    public configuracaoAtletaModel buscarPorAtletaId(Long id) throws SQLException {
        String sql = "SELECT a.nome,a.email,a.telefone,a.cidade,a.estado,a.posicao_principal,ps.bio,c.prefs_json "
                + "FROM Atletas a LEFT JOIN Perfil_social_atleta ps ON ps.id_atleta=a.id "
                + "LEFT JOIN ConfiguracoesAtleta c ON c.atleta_id=a.id WHERE a.id=?";
        try (Connection cn = ConnectionFactory.getConnection(); PreparedStatement p = cn.prepareStatement(sql)) {
            p.setLong(1, id);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return null;
                configuracaoAtletaModel m = new configuracaoAtletaModel();
                m.setAtletaId(id); m.setNome(r.getString("nome")); m.setEmail(r.getString("email"));
                m.setTelefone(r.getString("telefone")); m.setCidade(r.getString("cidade"));
                m.setEstado(r.getString("estado")); m.setPosicao(r.getString("posicao_principal"));
                m.setBio(r.getString("bio"));
                Map<String, Object> prefs = gson.fromJson(r.getString("prefs_json"), mapType);
                if (prefs != null) {
                    m.setNotifNovasOportunidades(bool(prefs,"notifNovasOportunidades",true));
                    m.setNotifAtualizacaoCandidatura(bool(prefs,"notifAtualizacaoCandidatura",true));
                    m.setNotifNovosSeguidores(bool(prefs,"notifNovosSeguidores",true));
                    m.setNotifNovasMensagens(bool(prefs,"notifNovasMensagens",true));
                    m.setVisibilidadePerfil(str(prefs,"visibilidadePerfil","PUBLICO"));
                    m.setExibirContatoClubes(bool(prefs,"exibirContatoClubes",true));
                    m.setPermitirMensagensClubes(bool(prefs,"permitirMensagensClubes",true));
                    m.setAutenticacaoDoisFatores(bool(prefs,"autenticacaoDoisFatores",false));
                }
                return m;
            }
        }
    }

    public void salvarOuAtualizar(configuracaoAtletaModel m) throws SQLException {
        try (Connection cn = ConnectionFactory.getConnection()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement p = cn.prepareStatement("UPDATE Atletas SET nome=?,email=?,telefone=?,cidade=?,estado=?,posicao_principal=? WHERE id=?")) {
                    p.setString(1,m.getNome()); p.setString(2,m.getEmail()); p.setString(3,m.getTelefone());
                    p.setString(4,m.getCidade()); p.setString(5,m.getEstado()); p.setString(6,m.getPosicao()); p.setLong(7,m.getAtletaId());
                    p.executeUpdate();
                }
                try (PreparedStatement p = cn.prepareStatement("INSERT INTO ConfiguracoesAtleta(atleta_id,prefs_json,bio) VALUES(?,?,?) ON DUPLICATE KEY UPDATE prefs_json=VALUES(prefs_json),bio=VALUES(bio)")) {
                    p.setLong(1,m.getAtletaId()); p.setString(2,gson.toJson(m)); p.setString(3,m.getBio()); p.executeUpdate();
                }
                try (PreparedStatement p = cn.prepareStatement("INSERT IGNORE INTO Perfil_social_atleta(id_atleta,nome_usuario,bio,publicacoes,seguidores,seguindo) VALUES(?,?,'',0,0,0)")) {
                    p.setLong(1,m.getAtletaId()); p.setString(2,"atleta"+m.getAtletaId()); p.executeUpdate();
                }
                try (PreparedStatement p = cn.prepareStatement("UPDATE Perfil_social_atleta SET bio=? WHERE id_atleta=?")) {
                    p.setString(1,m.getBio()); p.setLong(2,m.getAtletaId()); p.executeUpdate();
                }
                cn.commit();
            } catch (Exception e) {
                cn.rollback(); if (e instanceof SQLException se) throw se; throw new SQLException(e);
            } finally { cn.setAutoCommit(true); }
        }
    }
    private boolean bool(Map<String,Object> m,String k,boolean d){Object v=m.get(k);return v instanceof Boolean b?b:d;}
    private String str(Map<String,Object> m,String k,String d){Object v=m.get(k);return v==null?d:String.valueOf(v);}
}
