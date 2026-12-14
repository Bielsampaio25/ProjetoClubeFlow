package service;

import com.google.gson.*;
import connection.ConnectionFactory;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.*;

/** Regras de assinatura centralizadas. A identidade vem exclusivamente da sessão. */
public final class PlanosService {
    private PlanosService() {}
    public enum Plano { START, PRO, ELITE }
    public record Conta(String tipo, long id) {}
    public static final class Bloqueio extends RuntimeException {
        public final int status;
        public Bloqueio(int status, String mensagem) { super(mensagem); this.status = status; }
    }
    public static Connection conexao() throws SQLException {
        Connection c = ConnectionFactory.getConnection();
        if (c == null) throw new SQLException("Banco indisponível");
        return c;
    }
    public static Conta conta(HttpServletRequest req) throws SQLException {
        HttpSession s = req.getSession(false);
        if (s == null || s.getAttribute("email") == null)
            throw new Bloqueio(401, "Sessão expirada. Faça login novamente.");
        String tipo = String.valueOf(s.getAttribute("tipoUsuario")).toUpperCase(Locale.ROOT);
        String sql = switch (tipo) {
            case "ATLETA" -> "SELECT id FROM Atletas WHERE email=?";
            case "CLUBE" -> "SELECT id FROM Clubes WHERE email_corporativo=?";
            default -> throw new Bloqueio(401, "Sessão inválida.");
        };
        try (Connection c = conexao(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, s.getAttribute("email").toString());
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) return new Conta(tipo, r.getLong(1));
            }
        }
        throw new Bloqueio(401, "Conta não encontrada.");
    }
    public static Conta conta(HttpServletRequest req, String tipo) throws SQLException {
        Conta a = conta(req);
        if (!a.tipo().equals(tipo)) throw new Bloqueio(403, "Funcionalidade não disponível nesta área.");
        return a;
    }
    private static void chave(PreparedStatement p, Conta a) throws SQLException {
        p.setString(1, a.tipo()); p.setLong(2, a.id());
    }
    private static Plano lerPlano(Connection c, Conta a, boolean lock) throws SQLException {
        if (lock) {
            try (PreparedStatement p = c.prepareStatement("INSERT INTO flow_planos(tipo,usuario_id) VALUES (?,?) ON CONFLICT DO NOTHING")) {
                chave(p,a); p.executeUpdate();
            }
        }
        try (PreparedStatement p = c.prepareStatement("SELECT CASE WHEN plano='START' OR (valido_ate>now() AND EXISTS (SELECT 1 FROM flow_pagamentos pg WHERE pg.referencia=flow_planos.pagamento_ref AND pg.status='APROVADO' AND pg.tipo=flow_planos.tipo AND pg.usuario_id=flow_planos.usuario_id AND pg.plano=flow_planos.plano AND pg.modo_teste=?)) THEN plano ELSE 'START' END FROM flow_planos WHERE tipo=? AND usuario_id=?" + (lock ? " FOR UPDATE" : ""))) {
            p.setBoolean(1,PagamentosService.teste()); p.setString(2,a.tipo()); p.setLong(3,a.id());
            try (ResultSet r = p.executeQuery()) { return r.next() ? Plano.valueOf(r.getString(1)) : Plano.START; }
        }
    }
    public static Plano plano(Conta a) throws SQLException {
        try (Connection c = conexao()) { return lerPlano(c,a,false); }
    }
    public static String nome(Conta a, Plano p) {
        return (a.tipo().equals("ATLETA") ? "Flow " : "Clube ") + switch(p) {case START -> "Start"; case PRO -> "Pro"; case ELITE -> "Elite";};
    }
    public static int preco(Conta a, Plano p) {
        return switch(p) {case START -> 0; case PRO -> a.tipo().equals("ATLETA") ? 1590 : 1990; case ELITE -> a.tipo().equals("ATLETA") ? 3090 : 3990;};
    }
    public static int limite(Plano p, String recurso) {
        return switch (recurso) {
            case "fotos" -> switch(p) {case START -> 10; case PRO -> 60; case ELITE -> -1;};
            case "videos" -> switch(p) {case START -> 3; case PRO -> 20; case ELITE -> -1;};
            case "analises" -> switch(p) {case START -> 1; case PRO -> 5; case ELITE -> 15;};
            case "oportunidades" -> switch(p) {case START -> 5; case PRO -> 15; case ELITE -> -1;};
            default -> throw new IllegalArgumentException("Recurso inválido");
        };
    }
    private static String periodo(String recurso) {
        // Fotos/vídeos: cumulativos. Análises e oportunidades: mês civil na Bahia.
        return recurso.equals("fotos") || recurso.equals("videos") ? "DATE '1970-01-01'" : "date_trunc('month', now() AT TIME ZONE 'America/Bahia')::date";
    }
    private static long consumo(Connection c, Conta a, String recurso) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT quantidade FROM flow_consumo WHERE tipo=? AND usuario_id=? AND recurso=? AND periodo=" + periodo(recurso))) {
            chave(p,a); p.setString(3,recurso);
            try (ResultSet r = p.executeQuery()) { return r.next() ? r.getLong(1) : 0; }
        }
    }
    public static boolean demo() { return false; }
    public static Map<String,Object> estado(Conta a) throws SQLException {
        try (Connection c = conexao()) {
            Plano plano = lerPlano(c,a,false);
            Map<String,Object> recursos = new LinkedHashMap<>();
            for (String r : List.of("fotos","videos",a.tipo().equals("ATLETA") ? "analises" : "oportunidades"))
                recursos.put(r, Map.of("usado",consumo(c,a,r),"limite",limite(plano,r)));
            return Map.of("sucesso",true,"tipo",a.tipo(),"plano",plano.name(),"nome",nome(a,plano),"demo",false,"pagamentoDisponivel",PagamentosService.disponivel(),"modoTeste",PagamentosService.teste(),"recursos",recursos);
        }
    }
    public static void comprar(Conta a, Plano plano, String metodo) throws SQLException {
        boolean gratuito = plano == Plano.START;
        if (!gratuito) throw new Bloqueio(403,"Planos pagos exigem confirmação pelo Mercado Pago.");
        if (!"GRATUITO".equals(metodo))
            throw new Bloqueio(400,"Método de pagamento inválido.");
        try (Connection c = conexao()) {
            c.setAutoCommit(false);
            try {
                if (lerPlano(c,a,true) == plano) { c.rollback(); return; }
                try (PreparedStatement p = c.prepareStatement("UPDATE flow_planos SET plano=?, valido_ate=NULL, pagamento_ref=NULL, atualizado_em=now() WHERE tipo=? AND usuario_id=?")) {
                    p.setString(1,plano.name()); p.setString(2,a.tipo()); p.setLong(3,a.id()); p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement("INSERT INTO flow_compras(tipo,usuario_id,plano,valor_centavos,metodo,status) VALUES (?,?,?,?,?,?)")) {
                    chave(p,a); p.setString(3,plano.name()); p.setInt(4,preco(a,plano)); p.setString(5,metodo); p.setString(6,gratuito ? "GRATUITO" : "SIMULADO"); p.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) { c.rollback(); throw e; }
        }
    }
    public static void exigir(Conta a, Plano minimo) throws SQLException {
        if (plano(a).ordinal() < minimo.ordinal()) throw new Bloqueio(403,"Recurso exclusivo do plano " + nome(a,minimo) + " ou superior. Acesse Planos.");
    }
    public static boolean filtro(String valor) { return valor != null && !valor.isBlank() && !Set.of("TODAS","TODOS","GERAL").contains(valor.trim().toUpperCase(Locale.ROOT)); }
    public static void erro(HttpServletResponse resp, Bloqueio e) throws IOException {
        resp.setStatus(e.status); resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(new Gson().toJson(Map.of("sucesso",false,"mensagem",e.getMessage())));
    }
    /** Serializa operações por conta. A reserva é revertida se a ação não concluir. */
    public static final class Reserva implements AutoCloseable {
        private final Connection c;
        private final Conta a;
        private boolean concluida;
        private Reserva(Conta a, Map<String,Integer> quantidades) throws SQLException {
            this.a = a; c = PlanosService.conexao();
            try {
                c.setAutoCommit(false);
                Plano plano = lerPlano(c,a,true);
                for (var item : quantidades.entrySet()) {
                    String r = item.getKey(); int qtd = item.getValue();
                    if (qtd <= 0) continue;
                    int max = limite(plano,r);
                    if (max >= 0 && consumo(c,a,r) + qtd > max)
                        throw new Bloqueio(403,"Limite de " + r + " do " + nome(a,plano) + " atingido. Acesse Planos para ampliar seu limite.");
                    try (PreparedStatement p = c.prepareStatement("INSERT INTO flow_consumo(tipo,usuario_id,recurso,periodo,quantidade) VALUES (?,?,?," + periodo(r) + ",?) ON CONFLICT(tipo,usuario_id,periodo,recurso) DO UPDATE SET quantidade=flow_consumo.quantidade+EXCLUDED.quantidade")) {
                        chave(p,a); p.setString(3,r); p.setInt(4,qtd); p.executeUpdate();
                    }
                }
            } catch (SQLException | RuntimeException e) { try { c.rollback(); } finally { c.close(); } throw e; }
        }
        public void registrarEvolucao(JsonObject resultado) throws SQLException {
            JsonObject dados = resultado.has("dados") && resultado.get("dados").isJsonObject() ? resultado.getAsJsonObject("dados") : resultado;
            JsonObject stats = new JsonObject();
            for (String key : List.of("estatisticas", "indicadores")) {
                if (dados.has(key) && dados.get(key).isJsonObject())
                    dados.getAsJsonObject(key).entrySet().forEach(e -> stats.add(e.getKey(),e.getValue()));
            }
            JsonElement nota = JsonNull.INSTANCE;
            for (String key : List.of("avaliacao_ia","avaliacoes_ia","avaliacoes","avaliacao")) {
                if (dados.has(key) && dados.get(key).isJsonObject()) {
                    JsonObject aval = dados.getAsJsonObject(key);
                    if (aval.has("nota_media")) nota = aval.get("nota_media");
                    else if (aval.has("nota_geral")) nota = aval.get("nota_geral");
                    break;
                }
            }
            if (nota.isJsonNull() && dados.has("nota_media")) nota = dados.get("nota_media");
            try (PreparedStatement p = c.prepareStatement("INSERT INTO flow_evolucao(atleta_id,estatisticas,nota) VALUES (?,?::jsonb,?::jsonb)")) {
                p.setLong(1,a.id()); p.setString(2,stats.toString()); p.setString(3,nota.toString()); p.executeUpdate();
            }
        }
        public Connection conexao() { return c; }
        public void confirmar() throws SQLException { c.commit(); concluida = true; }
        @Override public void close() throws SQLException { try { if (!concluida) c.rollback(); } finally { c.close(); } }
    }
    public static Reserva reservar(Conta a, String recurso, int quantidade) throws SQLException { return new Reserva(a,Map.of(recurso,quantidade)); }
    public static Reserva midias(Conta a, List<String> mimes) throws SQLException {
        int fotos = 0, videos = 0;
        for (String mime : mimes) { if (mime.startsWith("image/")) fotos++; else if (mime.startsWith("video/")) videos++; }
        return new Reserva(a,Map.of("fotos",fotos,"videos",videos));
    }
    public static List<Map<String,Object>> pontuacao(Conta a) throws SQLException {
        exigir(a,Plano.PRO);
        List<Map<String,Object>> lista = new ArrayList<>();
        try (Connection c=conexao(); PreparedStatement p=c.prepareStatement("SELECT tipo_acao, COUNT(*), SUM(xp_ganho) FROM HistoricoGamificacao WHERE id_atleta=? GROUP BY tipo_acao ORDER BY SUM(xp_ganho) DESC")) {
            p.setLong(1,a.id()); try(ResultSet r=p.executeQuery()) { while(r.next()) lista.add(Map.of("acao",r.getString(1),"eventos",r.getLong(2),"xp",r.getLong(3))); }
        }
        return lista;
    }
    public static List<Map<String,Object>> evolucao(Conta a) throws SQLException {
        exigir(a,Plano.ELITE);
        List<Map<String,Object>> lista = new ArrayList<>();
        try (Connection c=conexao(); PreparedStatement p=c.prepareStatement("SELECT registrado_em,estatisticas,nota FROM flow_evolucao WHERE atleta_id=? ORDER BY id DESC")) {
            p.setLong(1,a.id()); try(ResultSet r=p.executeQuery()) { while(r.next()) lista.add(Map.of("data",r.getTimestamp(1).toInstant().toString(),"estatisticas",JsonParser.parseString(r.getString(2)),"nota",JsonParser.parseString(r.getString(3)))); }
        }
        return lista;
    }
}
