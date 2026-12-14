package controller;

import com.google.gson.Gson;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import service.PlanosService;
import service.PlanosService.*;

@WebServlet("/api/planos")
public class planosController extends HttpServlet {
    private final Gson gson = new Gson();
    private void json(HttpServletResponse res, Object dados) throws IOException {
        res.setContentType("application/json;charset=UTF-8");
        res.setHeader("Cache-Control","no-store");
        res.getWriter().write(gson.toJson(dados));
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res) throws IOException {
        try {
            Conta conta = PlanosService.conta(req);
            String acao = req.getParameter("acao");
            if ("pontuacao".equals(acao) || "evolucao".equals(acao)) {
                if (!"ATLETA".equals(conta.tipo())) throw new Bloqueio(403,"Acesso restrito a atletas.");
                json(res,"pontuacao".equals(acao) ? PlanosService.pontuacao(conta) : PlanosService.evolucao(conta));
            } else json(res,PlanosService.estado(conta));
        } catch (Bloqueio e) { PlanosService.erro(res,e); }
        catch (SQLException e) { log("Erro ao consultar planos",e); res.setStatus(500); json(res,Map.of("sucesso",false,"mensagem","Não foi possível consultar os planos.")); }
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res) throws IOException {
        // Exige cabeçalho não simples para impedir POST cross-site por formulário.
        if (!"1".equals(req.getHeader("X-Flow-Checkout"))) { PlanosService.erro(res,new Bloqueio(403,"Checkout inválido.")); return; }
        try {
            Conta conta = PlanosService.conta(req);
            Plano plano = Plano.valueOf(req.getParameter("plano"));
            String metodo = req.getParameter("metodo");
            if (metodo == null) throw new Bloqueio(400,"Selecione o método de pagamento.");
            PlanosService.comprar(conta,plano,metodo);
            json(res,Map.of("sucesso",true,"mensagem",plano==Plano.START ? "Seu plano gratuito está ativo!" : "Compra simulada concluída! Bem-vindo ao " + PlanosService.nome(conta,plano) + ". Seus novos recursos estão liberados!"));
        } catch (Bloqueio e) { PlanosService.erro(res,e); }
        catch (IllegalArgumentException | NullPointerException e) { PlanosService.erro(res,new Bloqueio(400,"Plano inválido.")); }
        catch (SQLException e) { log("Erro ao ativar plano",e); res.setStatus(500); json(res,Map.of("sucesso",false,"mensagem","Não foi possível ativar o plano.")); }
    }
}
