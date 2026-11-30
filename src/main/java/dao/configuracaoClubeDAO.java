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
import models.configuracaoClubeModel;

public class configuracaoClubeDAO {
    private final Gson gson = new Gson();
    private final Type mapType = new TypeToken<Map<String,Object>>() {}.getType();
    public configuracaoClubeModel buscarPorClubeId(Long id) throws SQLException {
        String sql="SELECT c.nome_clube,c.cidade,c.estado,c.nome_responsavel,co.bio,co.prefs_json FROM Clubes c LEFT JOIN ConfiguracoesClube co ON co.clube_id=c.id WHERE c.id=?";
        try(Connection cn=ConnectionFactory.getConnection();PreparedStatement p=cn.prepareStatement(sql)){
            p.setLong(1,id);try(ResultSet r=p.executeQuery()){if(!r.next())return null;configuracaoClubeModel m=new configuracaoClubeModel();m.setClubeId(id);m.setNome(r.getString("nome_clube"));m.setResponsavel(r.getString("nome_responsavel"));m.setCidade(r.getString("cidade"));m.setEstado(r.getString("estado"));m.setBio(r.getString("bio"));Map<String,Object> pr=gson.fromJson(r.getString("prefs_json"),mapType);if(pr!=null){m.setNotifNovosTalentos(bool(pr,"notifNovosTalentos",true));m.setNotifNovosInteresses(bool(pr,"notifNovosInteresses",true));m.setNotifNovosSeguidores(bool(pr,"notifNovosSeguidores",true));m.setNotifNovasMensagens(bool(pr,"notifNovasMensagens",true));m.setVisibilidadePerfil(str(pr,"visibilidadePerfil","PUBLICO"));m.setExibirDadosContato(bool(pr,"exibirDadosContato",true));m.setPermitirMensagensExternas(bool(pr,"permitirMensagensExternas",true));m.setPermitirPedidosSeguidor(bool(pr,"permitirPedidosSeguidor",true));m.setAutenticacaoDoisFatores(bool(pr,"autenticacaoDoisFatores",false));}return m;}}
    }
    public void salvarOuAtualizar(configuracaoClubeModel m) throws SQLException {
        try(Connection cn=ConnectionFactory.getConnection()){cn.setAutoCommit(false);try{try(PreparedStatement p=cn.prepareStatement("UPDATE Clubes SET nome_clube=?,cidade=?,estado=?,nome_responsavel=? WHERE id=?")){p.setString(1,m.getNome());p.setString(2,m.getCidade());p.setString(3,m.getEstado());p.setString(4,m.getResponsavel());p.setLong(5,m.getClubeId());p.executeUpdate();}try(PreparedStatement p=cn.prepareStatement("INSERT INTO ConfiguracoesClube(clube_id,bio,prefs_json) VALUES(?,?,?) ON DUPLICATE KEY UPDATE bio=VALUES(bio),prefs_json=VALUES(prefs_json)")){p.setLong(1,m.getClubeId());p.setString(2,m.getBio());p.setString(3,gson.toJson(m));p.executeUpdate();}cn.commit();}catch(Exception e){cn.rollback();if(e instanceof SQLException se)throw se;throw new SQLException(e);}finally{cn.setAutoCommit(true);}}
    }
    private boolean bool(Map<String,Object> m,String k,boolean d){Object v=m.get(k);return v instanceof Boolean b?b:d;}
    private String str(Map<String,Object> m,String k,String d){Object v=m.get(k);return v==null?d:String.valueOf(v);}
}
