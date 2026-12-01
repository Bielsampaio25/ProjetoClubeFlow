package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import connection.ConnectionFactory;

public class timelineDAO {

    public static class Ator {

        public String tipo;
        public int id;
        public String nome;
        public byte[] foto;

        public Ator(String t, int i, String n, byte[] f) {
            tipo = t;
            id = i;
            nome = n;
            foto = f;
        }
    }

    public Ator obterAtor(String email, String tipo) throws SQLException {
        String sql = "atleta".equalsIgnoreCase(tipo)
                ? "SELECT id,nome,foto_perfil FROM Atletas WHERE email=?"
                : "SELECT id,nome_clube,NULL::bytea AS foto_perfil FROM Clubes WHERE email_corporativo=?";

        try (Connection c = ConnectionFactory.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setString(1, email);

            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    return new Ator(
                            tipo.toUpperCase(),
                            r.getInt(1),
                            r.getString(2),
                            r.getBytes(3)
                    );
                }
            }
        }

        return null;
    }

    public List<Map<String, Object>> feed(Ator viewer) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();

        String sql = """
            SELECT p.id,
                   p.autor_tipo,
                   p.autor_id,
                   p.texto,
                   p.tipo_publicacao,
                   p.data_publicacao,
                   p.curtidas_iniciais,
                   p.comentarios_iniciais,
                   a.nome AS atleta_nome,
                   a.foto_perfil,
                   c.nome_clube,
                   (SELECT COUNT(*)
                    FROM TimelineCurtidas l
                    WHERE l.publicacao_id = p.id) AS likes,
                   (SELECT COUNT(*)
                    FROM TimelineComentarios cm
                    WHERE cm.publicacao_id = p.id) AS comments,
                   (SELECT COUNT(*)
                    FROM TimelineCurtidas l
                    WHERE l.publicacao_id = p.id
                    AND l.ator_tipo = ?
                    AND l.ator_id = ?) AS liked
            FROM TimelinePublicacoes p
            LEFT JOIN Atletas a
                ON p.autor_tipo = 'ATLETA'
                AND a.id = p.autor_id
            LEFT JOIN Clubes c
                ON p.autor_tipo = 'CLUBE'
                AND c.id = p.autor_id
            ORDER BY p.data_publicacao DESC, p.id DESC
            """;

        try (Connection cn = ConnectionFactory.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setObject(1, viewer.tipo, java.sql.Types.OTHER);
            ps.setInt(2, viewer.id);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();

                    m.put("id", rs.getLong("id"));
                    m.put("autorTipo", rs.getString("autor_tipo"));
                    m.put("autorId", rs.getInt("autor_id"));
                    m.put("nome", "ATLETA".equals(rs.getString("autor_tipo"))
                            ? rs.getString("atleta_nome")
                            : rs.getString("nome_clube"));

                    m.put("fotoPerfil", rs.getBytes("foto_perfil"));
                    m.put("texto", rs.getString("texto"));
                    m.put("tipo", rs.getString("tipo_publicacao"));
                    m.put("data", rs.getTimestamp("data_publicacao"));
                    m.put("curtidas", rs.getInt("curtidas_iniciais") + rs.getInt("likes"));
                    m.put("comentarios", rs.getInt("comentarios_iniciais") + rs.getInt("comments"));
                    m.put("curtido", rs.getInt("liked") > 0);
                    m.put("midias", midias(cn, rs.getLong("id")));

                    list.add(m);
                }
            }
        }

        return list;
    }

    private List<Map<String, Object>> midias(Connection c, long id) throws SQLException {
        List<Map<String, Object>> l = new ArrayList<>();

        String sql = """
            SELECT arquivo, nome_arquivo, mime_type, tipo
            FROM TimelineMidias
            WHERE publicacao_id = ?
            ORDER BY ordem, id
            """;

        try (PreparedStatement p = c.prepareStatement(sql)) {

            p.setLong(1, id);

            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();

                    m.put("arquivo", r.getBytes(1));
                    m.put("nome", r.getString(2));
                    m.put("mime", r.getString(3));
                    m.put("tipo", r.getString(4));

                    l.add(m);
                }
            }
        }

        return l;
    }

    public long publicar(Ator a, String texto, List<Midia> files) throws SQLException {

        try (Connection c = ConnectionFactory.getConnection()) {

            c.setAutoCommit(false);

            try {

                String tipo = files.stream()
                        .anyMatch(x -> x.mime.startsWith("video/"))
                        ? "VIDEO"
                        : files.isEmpty() ? "TEXTO" : "FOTO";

                long id;

                String sqlPublicacao = """
                    INSERT INTO TimelinePublicacoes (
                        autor_tipo,
                        autor_id,
                        texto,
                        tipo_publicacao
                    )
                    VALUES (?, ?, ?, ?)
                    """;

                try (PreparedStatement p = c.prepareStatement(
                        sqlPublicacao,
                        Statement.RETURN_GENERATED_KEYS)) {

                    p.setObject(1, a.tipo, java.sql.Types.OTHER);
                    p.setInt(2, a.id);
                    p.setString(3, texto);
                    p.setObject(4, tipo, java.sql.Types.OTHER);

                    p.executeUpdate();

                    try (ResultSet r = p.getGeneratedKeys()) {

                        if (!r.next()) {
                            throw new SQLException("Não foi possível recuperar o ID da publicação.");
                        }

                        id = r.getLong("id");
                    }
                }

                int ordem = 0;

                String sqlMidia = """
                    INSERT INTO TimelineMidias (
                        publicacao_id,
                        arquivo,
                        nome_arquivo,
                        mime_type,
                        tipo,
                        ordem
                    )
                    VALUES (?, ?, ?, ?, ?, ?)
                    """;

                for (Midia f : files) {

                    try (PreparedStatement p = c.prepareStatement(sqlMidia)) {

                        p.setLong(1, id);
                        p.setBytes(2, f.bytes);
                        p.setString(3, f.name);
                        p.setString(4, f.mime);

                        p.setObject(
                                5,
                                f.mime.startsWith("video/") ? "VIDEO" : "FOTO",
                                java.sql.Types.OTHER
                        );

                        p.setInt(6, ordem++);
                        p.executeUpdate();
                    }
                }

                c.commit();

                return id;

            } catch (Exception e) {

                c.rollback();
                e.printStackTrace();

                if (e instanceof SQLException s) {
                    throw s;
                }

                throw new SQLException(e);

            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    public boolean curtir(Ator a, long post) throws SQLException {

        try (Connection c = ConnectionFactory.getConnection()) {

            String sqlConsulta = """
                SELECT id
                FROM TimelineCurtidas
                WHERE publicacao_id = ?
                AND ator_tipo = ?
                AND ator_id = ?
                """;

            try (PreparedStatement p = c.prepareStatement(sqlConsulta)) {

                p.setLong(1, post);
                p.setObject(2, a.tipo, java.sql.Types.OTHER);
                p.setInt(3, a.id);

                try (ResultSet r = p.executeQuery()) {

                    if (r.next()) {

                        String sqlExcluir = """
                            DELETE FROM TimelineCurtidas
                            WHERE id = ?
                            """;

                        try (PreparedStatement d = c.prepareStatement(sqlExcluir)) {

                            d.setLong(1, r.getLong(1));
                            d.executeUpdate();
                        }

                        return false;
                    }
                }
            }

            String sqlInserir = """
                INSERT INTO TimelineCurtidas (
                    publicacao_id,
                    ator_tipo,
                    ator_id
                )
                VALUES (?, ?, ?)
                """;

            try (PreparedStatement p = c.prepareStatement(sqlInserir)) {

                p.setLong(1, post);
                p.setObject(2, a.tipo, java.sql.Types.OTHER);
                p.setInt(3, a.id);

                p.executeUpdate();

                return true;
            }
        }
    }

    public void comentar(Ator a, long post, String texto) throws SQLException {

        String sql = """
            INSERT INTO TimelineComentarios (
                publicacao_id,
                ator_tipo,
                ator_id,
                texto
            )
            VALUES (?, ?, ?, ?)
            """;

        try (Connection c = ConnectionFactory.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setLong(1, post);
            p.setObject(2, a.tipo, java.sql.Types.OTHER);
            p.setInt(3, a.id);
            p.setString(4, texto);

            p.executeUpdate();
        }
    }

    public List<Map<String, Object>> comentarios(long post) throws SQLException {

        List<Map<String, Object>> l = new ArrayList<>();

        String sql = """
            SELECT cm.id,
                   cm.ator_tipo,
                   cm.ator_id,
                   cm.texto,
                   cm.data_comentario,
                   a.nome AS atleta_nome,
                   c.nome_clube
            FROM TimelineComentarios cm
            LEFT JOIN Atletas a
                ON cm.ator_tipo = 'ATLETA'
                AND a.id = cm.ator_id
            LEFT JOIN Clubes c
                ON cm.ator_tipo = 'CLUBE'
                AND c.id = cm.ator_id
            WHERE cm.publicacao_id = ?
            ORDER BY cm.data_comentario ASC
            """;

        try (Connection cn = ConnectionFactory.getConnection();
             PreparedStatement p = cn.prepareStatement(sql)) {

            p.setLong(1, post);

            try (ResultSet r = p.executeQuery()) {

                while (r.next()) {

                    Map<String, Object> m = new LinkedHashMap<>();

                    m.put("id", r.getLong("id"));

                    m.put("nome", "ATLETA".equals(r.getString("ator_tipo"))
                            ? r.getString("atleta_nome")
                            : r.getString("nome_clube"));

                    m.put("texto", r.getString("texto"));
                    m.put("data", r.getTimestamp("data_comentario"));

                    l.add(m);
                }
            }
        }

        return l;
    }

    public void story(Ator a, Midia m) throws SQLException {

        String sql = """
            INSERT INTO TimelineStories (
                ator_tipo,
                ator_id,
                arquivo,
                nome_arquivo,
                mime_type,
                expira_em
            )
            VALUES (?, ?, ?, ?, ?, NOW() + INTERVAL '24 hours')
            """;

        try (Connection c = ConnectionFactory.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {

            p.setObject(1, a.tipo, java.sql.Types.OTHER);
            p.setInt(2, a.id);
            p.setBytes(3, m.bytes);
            p.setString(4, m.name);
            p.setString(5, m.mime);

            p.executeUpdate();
        }
    }

    public List<Map<String, Object>> stories(Ator viewer) throws SQLException {

        List<Map<String, Object>> l = new ArrayList<>();

        String sql = """
            SELECT s.id,
                   s.ator_tipo,
                   s.ator_id,
                   s.arquivo,
                   s.mime_type,
                   s.data_criacao,
                   a.nome AS atleta_nome,
                   c.nome_clube
            FROM TimelineStories s
            LEFT JOIN Atletas a
                ON s.ator_tipo = 'ATLETA'
                AND a.id = s.ator_id
            LEFT JOIN Clubes c
                ON s.ator_tipo = 'CLUBE'
                AND c.id = s.ator_id
            WHERE s.expira_em > NOW()
            ORDER BY s.data_criacao DESC
            """;

        try (Connection c = ConnectionFactory.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet r = p.executeQuery()) {

            while (r.next()) {

                Map<String, Object> m = new LinkedHashMap<>();

                m.put("id", r.getLong("id"));
                m.put("autorTipo", r.getString("ator_tipo"));
                m.put("autorId", r.getInt("ator_id"));

                m.put("nome", "ATLETA".equals(r.getString("ator_tipo"))
                        ? r.getString("atleta_nome")
                        : r.getString("nome_clube"));

                m.put("arquivo", r.getBytes("arquivo"));
                m.put("mime", r.getString("mime_type"));
                m.put("data", r.getTimestamp("data_criacao"));

                l.add(m);
            }
        }

        return l;
    }

    public static class Midia {

        public byte[] bytes;
        public String name, mime;

        public Midia(byte[] b, String n, String m) {
            bytes = b;
            name = n;
            mime = m;
        }
    }
}
