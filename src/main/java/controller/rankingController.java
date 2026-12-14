package controller;
import service.PlanosService;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSerializer;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import models.rankingAtletaModel;
import service.RankingService;
import dao.clubeDAO;

@WebServlet(name = "rankingController", urlPatterns = {"/api/clube/ranking"})
public class rankingController extends HttpServlet {

    private final RankingService rankingService = new RankingService();

    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(LocalDateTime.class,
                    (JsonSerializer<LocalDateTime>) (src, typeOfSrc, context) ->
                            context.serialize(src.toString()))
            .create();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json;charset=UTF-8");
        Long clubeId = extrairClubeIdAutenticado(req.getSession(false));
        if (clubeId == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            escreverJson(resp, erro("Acesso restrito a contas de clube autenticadas."));
            return;
        }

        String acao = req.getParameter("acao");
        try {
            boolean start = PlanosService.plano(new PlanosService.Conta("CLUBE",clubeId)) == PlanosService.Plano.START;
            if ("filtros".equalsIgnoreCase(acao)) {
                escreverJson(resp, start ? Map.of("categorias",List.of(),"posicoes",List.of()) : rankingService.obterOpcoesFiltros());
                return;
            }

            String tipo = req.getParameter("tipo");
            String categoria = req.getParameter("categoria");
            String posicao = req.getParameter("posicao");
            Integer limite = parseInt(req.getParameter("limite"));
            Integer offset = parseInt(req.getParameter("offset"));

            if (start) { tipo = "GERAL"; categoria = null; posicao = null; limite = 10; offset = 0; }
            List<rankingAtletaModel> ranking = rankingService.buscarClassificacao(
                    clubeId, tipo, categoria, posicao, limite, offset
            );

            Map<String, Object> resposta = new HashMap<>();
            resposta.put("sucesso", true);
            resposta.put("atualizadoEm", LocalDateTime.now().toString());
            resposta.put("atletas", ranking);
            resposta.put("top10", start);
            escreverJson(resp, resposta);
        } catch (SQLException ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escreverJson(resp, erro("Erro de integração ao consultar os dados da gamificação."));
        }
    }

    private Long extrairClubeIdAutenticado(HttpSession session) {
        if (session == null || session.getAttribute("email") == null) return null;
        String tipo = String.valueOf(session.getAttribute("tipoUsuario"));
        if (!"clube".equalsIgnoreCase(tipo)) return null;
        try { return new clubeDAO().buscarIdPorEmail(String.valueOf(session.getAttribute("email"))); }
        catch (SQLException e) { return null; }
    }

    private Long parseLong(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(valor.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer parseInt(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(valor.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Map<String, Object> erro(String mensagem) {
        Map<String, Object> map = new HashMap<>();
        map.put("sucesso", false);
        map.put("mensagem", mensagem);
        return map;
    }

    private void escreverJson(HttpServletResponse resp, Object payload) throws IOException {
        try (PrintWriter out = resp.getWriter()) {
            out.print(gson.toJson(payload));
            out.flush();
        }
    }
}