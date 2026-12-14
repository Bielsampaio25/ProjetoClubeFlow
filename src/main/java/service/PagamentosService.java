package service;

import com.google.gson.*;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.net.http.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.time.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import service.PlanosService.*;

/** Checkout hospedado: valores e confirmação são decididos exclusivamente no servidor. */
public final class PagamentosService {
    private PagamentosService() {}
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static String env(String nome) { return System.getenv().getOrDefault(nome, "").trim(); }
    private static String base(String nome) { return env(nome).replaceAll("/+$", ""); }
    public static boolean teste() { return "true".equalsIgnoreCase(env("MP_MODO_TESTE")); }
    public static boolean disponivel() {
        String modo = env("MP_MODO_TESTE");
        return !env("MP_ACCESS_TOKEN").isBlank() && !env("MP_WEBHOOK_SECRET").isBlank()
                && base("MP_BASE_URL").startsWith("https://")
                && (env("MP_RETORNO_URL").isBlank() || base("MP_RETORNO_URL").startsWith("https://"))
                && ("true".equalsIgnoreCase(modo) || "false".equalsIgnoreCase(modo))
                && (teste() || !env("MP_ACCESS_TOKEN").startsWith("TEST-"));
    }
    private static void configurado() { if (!disponivel()) throw new Bloqueio(503,"Pagamento ainda não configurado."); }
    private static String texto(JsonObject obj, String chave) {
        JsonElement v = obj.get(chave); return v == null || v.isJsonNull() ? "" : v.getAsString();
    }
    private static JsonObject api(String caminho, Object dados) {
        configurado();
        try {
            var b = HttpRequest.newBuilder(URI.create("https://api.mercadopago.com" + caminho))
                    .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + env("MP_ACCESS_TOKEN"));
            if (dados != null) b.header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(dados)));
            else b.GET();
            var r = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() < 200 || r.statusCode() >= 300) throw new Bloqueio(502,"Mercado Pago retornou HTTP " + r.statusCode() + ". Verifique a integração.");
            return JsonParser.parseString(r.body()).getAsJsonObject();
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new Bloqueio(502,"Consulta de pagamento interrompida."); }
        catch (java.io.IOException | JsonParseException e) { throw new Bloqueio(502,"Não foi possível consultar o Mercado Pago."); }
    }
    private static String dataPreferencia(long minutos) {
        return OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(minutos)
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSxxx"));
    }
    private static boolean referenciaValida(String ref) {
        return ref != null && ref.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    }
    private static boolean idValido(String id) { return id != null && id.matches("[0-9]{1,25}"); }
    public static Map<String,Object> criar(Conta conta, Plano plano) throws SQLException {
        configurado();
        if (plano == Plano.START) throw new Bloqueio(400,"Plano gratuito não precisa de pagamento.");
        if (PlanosService.plano(conta) == plano) throw new Bloqueio(409,"Este plano já está ativo.");
        String ref = UUID.randomUUID().toString();
        int centavos = PlanosService.preco(conta,plano);
        try (Connection c = PlanosService.conexao(); PreparedStatement p = c.prepareStatement(
                "INSERT INTO flow_pagamentos(referencia,tipo,usuario_id,plano,valor_centavos,modo_teste) VALUES (?,?,?,?,?,?)")) {
            p.setString(1,ref); p.setString(2,conta.tipo()); p.setLong(3,conta.id()); p.setString(4,plano.name());
            p.setInt(5,centavos); p.setBoolean(6,teste()); p.executeUpdate();
        }
        String origem = env("MP_RETORNO_URL").isBlank() ? base("MP_BASE_URL") : base("MP_RETORNO_URL");
        String retorno = origem + "/pages/planos-" + (conta.tipo().equals("ATLETA") ? "atleta" : "clube") + ".html?pedido=" + ref;
        var item = Map.of("id",ref,"title",PlanosService.nome(conta,plano)+" - 30 dias","quantity",1,
                "currency_id","BRL","unit_price",BigDecimal.valueOf(centavos,2));
        var excluidos = List.of("ticket","atm","prepaid_card","digital_currency").stream().map(x -> Map.of("id",x)).toList();
        JsonObject resposta = api("/checkout/preferences", Map.of(
                "items",List.of(item),"external_reference",ref,
                "notification_url",base("MP_BASE_URL")+"/api/pagamentos/webhook?source_news=webhooks",
                "back_urls",Map.of("success",retorno,"pending",retorno,"failure",retorno),"auto_return","approved",
                "payment_methods",Map.of("excluded_payment_types",excluidos,"installments",1),
                "expires",true,"expiration_date_from",dataPreferencia(-1),"expiration_date_to",dataPreferencia(30)));
        String url = texto(resposta,"init_point"), pref = texto(resposta,"id"), vendedor = texto(resposta,"collector_id");
        if (!url.startsWith("https://") || pref.isBlank() || !idValido(vendedor)) throw new Bloqueio(502,"Checkout não disponibilizado.");
        try (Connection c = PlanosService.conexao(); PreparedStatement p = c.prepareStatement("UPDATE flow_pagamentos SET preferencia_id=?, vendedor_id=? WHERE referencia=?")) {
            p.setString(1,pref); p.setString(2,vendedor); p.setString(3,ref); p.executeUpdate();
        }
        return Map.of("sucesso",true,"checkoutUrl",url,"referencia",ref);
    }
    private record Pedido(String ref, Conta conta, Plano plano, int valor, boolean teste, String status, String pagamento, String vendedor) {}
    private static Pedido pedido(Connection c, String ref, boolean lock) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT * FROM flow_pagamentos WHERE referencia=?"+(lock?" FOR UPDATE":""))) {
            p.setString(1,ref); try (ResultSet r=p.executeQuery()) {
                return r.next() ? new Pedido(ref,new Conta(r.getString("tipo"),r.getLong("usuario_id")),Plano.valueOf(r.getString("plano")),
                        r.getInt("valor_centavos"),r.getBoolean("modo_teste"),r.getString("status"),r.getString("pagamento_id"),r.getString("vendedor_id")) : null;
            }
        }
    }
    private static void contaParam(PreparedStatement p, Conta a) throws SQLException { p.setString(1,a.tipo()); p.setLong(2,a.id()); }
    /** Usado tanto no webhook como na consulta manual; nunca confia no status da URL de retorno. */
    private static void atualizar(JsonObject pg, Conta solicitante, String refEsperada) throws SQLException {
        String ref=texto(pg,"external_reference"), id=texto(pg,"id"), status=texto(pg,"status");
        if (!referenciaValida(ref) || !idValido(id) || (refEsperada!=null && !refEsperada.equals(ref))) return;
        try (Connection c=PlanosService.conexao()) {
            c.setAutoCommit(false);
            try {
                Pedido inicial=pedido(c,ref,false);
                if (inicial==null || inicial.teste()!=teste() || (solicitante!=null && !inicial.conta().equals(solicitante))) { c.rollback(); return; }
                if (inicial.vendedor()==null || !inicial.vendedor().equals(texto(pg,"collector_id")) || !"BRL".equals(texto(pg,"currency_id")) || !pg.has("transaction_amount")
                        || pg.get("transaction_amount").getAsBigDecimal().compareTo(BigDecimal.valueOf(inicial.valor(),2))!=0
                        || (!teste() && (!pg.has("live_mode") || !pg.get("live_mode").getAsBoolean()))) { c.rollback(); return; }
                Conta a=inicial.conta();
                // Mesmo lock por conta utilizado pelas reservas de consumo.
                try (PreparedStatement p=c.prepareStatement("INSERT INTO flow_planos(tipo,usuario_id) VALUES (?,?) ON CONFLICT DO NOTHING")) { contaParam(p,a); p.executeUpdate(); }
                try (PreparedStatement p=c.prepareStatement("SELECT 1 FROM flow_planos WHERE tipo=? AND usuario_id=? FOR UPDATE")) { contaParam(p,a); try(ResultSet r=p.executeQuery()){r.next();} }
                Pedido atual=pedido(c,ref,true);
                if (atual.pagamento()!=null && !atual.pagamento().equals(id)) { c.rollback(); return; }
                boolean estorno = Set.of("refunded","charged_back").contains(status)
                        || (pg.has("transaction_amount_refunded") && !pg.get("transaction_amount_refunded").isJsonNull() && pg.get("transaction_amount_refunded").getAsBigDecimal().signum()>0);
                if (estorno) {
                    try (PreparedStatement p=c.prepareStatement("UPDATE flow_pagamentos SET status='ESTORNADO',pagamento_id=?,status_provedor=?,atualizado_em=now() WHERE referencia=?")) { p.setString(1,id);p.setString(2,status);p.setString(3,ref);p.executeUpdate(); }
                    try (PreparedStatement p=c.prepareStatement("UPDATE flow_planos SET plano='START',valido_ate=NULL,pagamento_ref=NULL,atualizado_em=now() WHERE tipo=? AND usuario_id=? AND pagamento_ref=?")) { contaParam(p,a);p.setString(3,ref);p.executeUpdate(); }
                } else if ("approved".equals(status) && "PENDENTE".equals(atual.status())) {
                    Instant aprovacao=OffsetDateTime.parse(texto(pg,"date_approved")).toInstant();
                    Timestamp data=Timestamp.from(aprovacao), validade=Timestamp.from(aprovacao.plus(Duration.ofDays(30)));
                    try (PreparedStatement p=c.prepareStatement("UPDATE flow_pagamentos SET status='APROVADO',pagamento_id=?,aprovado_em=?,metodo=?,status_provedor=?,atualizado_em=now() WHERE referencia=?")) { p.setString(1,id);p.setTimestamp(2,data);p.setString(3,texto(pg,"payment_method_id"));p.setString(4,status);p.setString(5,ref);p.executeUpdate(); }
                    try (PreparedStatement p=c.prepareStatement("UPDATE flow_planos SET plano=?,valido_ate=?,pagamento_ref=?,ultima_aprovacao=?,atualizado_em=now() WHERE tipo=? AND usuario_id=? AND (ultima_aprovacao IS NULL OR ultima_aprovacao<=?) AND ?>now()")) {
                        p.setString(1,atual.plano().name());p.setTimestamp(2,validade);p.setString(3,ref);p.setTimestamp(4,data);
                        p.setString(5,a.tipo());p.setLong(6,a.id());p.setTimestamp(7,data);p.setTimestamp(8,validade);p.executeUpdate();
                    }
                } else if ("PENDENTE".equals(atual.status())) {
                    try (PreparedStatement p=c.prepareStatement("UPDATE flow_pagamentos SET status_provedor=?,atualizado_em=now() WHERE referencia=?")) {p.setString(1,status);p.setString(2,ref);p.executeUpdate();}
                }
                c.commit();
            } catch (SQLException | RuntimeException e) { c.rollback();throw e; }
        }
    }
    public static Map<String,Object> verificar(Conta a,String ref) throws SQLException {
        configurado();
        if (ref==null || ref.isBlank()) {
            try(Connection c=PlanosService.conexao();PreparedStatement p=c.prepareStatement("SELECT referencia FROM flow_pagamentos WHERE tipo=? AND usuario_id=? AND modo_teste=? ORDER BY criado_em DESC LIMIT 1")) {
                contaParam(p,a);p.setBoolean(3,teste());try(ResultSet r=p.executeQuery()){if(r.next())ref=r.getString(1);}
            }
        }
        if (!referenciaValida(ref)) throw new Bloqueio(404,"Nenhum pedido encontrado.");
        Pedido pedido;
        try(Connection c=PlanosService.conexao()){pedido=pedido(c,ref,false);}
        if(pedido==null || !pedido.conta().equals(a) || pedido.teste()!=teste()) throw new Bloqueio(404,"Pedido não encontrado.");
        if(pedido.pagamento()!=null) atualizar(api("/v1/payments/"+pedido.pagamento(),null),a,ref);
        else {
            JsonObject resultado=api("/v1/payments/search?external_reference="+ref+"&sort=date_created&criteria=desc&limit=20",null);
            for(JsonElement v:resultado.getAsJsonArray("results")) {
                String pid=texto(v.getAsJsonObject(),"id");
                if(idValido(pid)) atualizar(api("/v1/payments/"+pid,null),a,ref);
                // Preferências podem ter várias tentativas. A primeira aprovada é registrada uma única vez.
                try(Connection c=PlanosService.conexao()){if(!"PENDENTE".equals(pedido(c,ref,false).status()))break;}
            }
        }
        try(Connection c=PlanosService.conexao()){pedido=pedido(c,ref,false);}
        String mensagem=switch(pedido.status()) {
            case "APROVADO" -> PlanosService.plano(a)==pedido.plano() ? "Pagamento aprovado! Bem-vindo ao "+PlanosService.nome(a,pedido.plano())+". Seus recursos estão liberados!" : "Pagamento aprovado. Confira seu plano atual.";
            case "ESTORNADO" -> "Pagamento estornado ou contestado.";
            default -> "Pagamento ainda não confirmado. Se já pagou, verifique novamente em instantes.";
        };
        return Map.of("sucesso",true,"status",pedido.status(),"mensagem",mensagem);
    }
    public static void webhook(HttpServletRequest req) throws SQLException {
        configurado();
        String id=req.getParameter("data.id"), assinatura=req.getHeader("x-signature"), requestId=req.getHeader("x-request-id");
        if (!idValido(id) || assinatura==null || requestId==null) throw new Bloqueio(401,"Notificação inválida.");
        Map<String,String> partes=new HashMap<>();
        for(String s:assinatura.split(",")){String[] v=s.trim().split("=",2);if(v.length==2)partes.put(v[0],v[1]);}
        String ts=partes.get("ts"), v1=partes.get("v1");
        if(ts==null || !ts.matches("[0-9]{1,20}") || v1==null || !v1.matches("[0-9a-fA-F]{64}")) throw new Bloqueio(401,"Assinatura inválida.");
        try {
            Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(env("MP_WEBHOOK_SECRET").getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
            byte[] esperado=mac.doFinal(("id:"+id+";request-id:"+requestId+";ts:"+ts+";").getBytes(StandardCharsets.UTF_8));
            if(!MessageDigest.isEqual(esperado,HexFormat.of().parseHex(v1))) throw new Bloqueio(401,"Assinatura inválida.");
        } catch(java.security.GeneralSecurityException e){throw new Bloqueio(500,"Falha ao validar assinatura.");}
        if("payment".equals(req.getParameter("type"))) atualizar(api("/v1/payments/"+id,null),null,null);
    }
}
