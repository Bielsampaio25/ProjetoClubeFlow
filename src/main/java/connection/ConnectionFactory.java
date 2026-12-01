package connection;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConnectionFactory {

    public static final String URL = "jdbc:postgresql://aws-0-us-west-2.pooler.supabase.com:5432/postgres";
    public static final String USER = "postgres.tcructbrbrsacqpkgmmw";
    public static final String PASSWORD = "clubeflow2504*";

    private static Connection conn;

    public static Connection getConnection() {
    try {
        Class.forName("org.postgresql.Driver");

        Connection conexao = DriverManager.getConnection(
            URL,
            USER,
            PASSWORD
        );

        System.out.println("Conexão com PostgreSQL estabelecida!");
        return conexao;

    } catch (ClassNotFoundException e) {
        System.out.println("Driver PostgreSQL não encontrado no Tomcat.");
        e.printStackTrace();
        return null;

    } catch (SQLException e) {
        System.out.println("Erro ao conectar ao PostgreSQL.");
        e.printStackTrace();
        return null;
    }
}
}
