package controller;

import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import models.configuracaoAtletaModel;
import service.ConfiguracaoAtletaService;
import dao.atletaDAO;

@WebServlet(name = "configuracaoAtletaController", urlPatterns = {"/api/atleta/configuracoes"})
public class configuracaoAtletaController extends HttpServlet {

    private final ConfiguracaoAtletaService service = new ConfiguracaoAtletaService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json;charset=UTF-8");
        Long atletaId = extrairAtletaIdAutenticado(req.getSession(false));
        if (atletaId == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            escreverJson(resp, erro("Acesso restrito a atletas autenticados."));
            return;
        }

        try {
            configuracaoAtletaModel cfg = service.obterConfiguracao(atletaId);
            if (cfg == null) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                escreverJson(resp, erro("Atleta não encontrado."));
                return;
            }
            escreverJson(resp, cfg);
        } catch (SQLException ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escreverJson(resp, erro("Erro ao carregar configurações do atleta."));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json;charset=UTF-8");
        Long atletaId = extrairAtletaIdAutenticado(req.getSession(false));
        if (atletaId == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            escreverJson(resp, erro("Acesso restrito a atletas autenticados."));
            return;
        }

        try {
            configuracaoAtletaModel cfg = gson.fromJson(lerCorpo(req), configuracaoAtletaModel.class);
            service.salvarConfiguracao(atletaId, cfg);
            req.getSession(false).setAttribute("email", cfg.getEmail());
            escreverJson(resp, sucesso("Configurações do atleta salvas com sucesso."));
        } catch (IllegalArgumentException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            escreverJson(resp, erro(ex.getMessage()));
        } catch (SQLException ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escreverJson(resp, erro("Erro ao salvar configurações no banco de dados."));
        }
    }

    private Long extrairAtletaIdAutenticado(HttpSession session) {
        if (session == null || session.getAttribute("email") == null) return null;
        String tipo = String.valueOf(session.getAttribute("tipoUsuario"));
        if (!"atleta".equalsIgnoreCase(tipo)) return null;
        int id = new atletaDAO().buscarIdPorEmail(String.valueOf(session.getAttribute("email")));
        return id > 0 ? (long) id : null;
    }

    private String lerCorpo(HttpServletRequest req) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            String linha;
            while ((linha = reader.readLine()) != null) {
                sb.append(linha);
            }
        }
        return sb.toString();
    }

    private Map<String, Object> sucesso(String mensagem) {
        Map<String, Object> map = new HashMap<>();
        map.put("sucesso", true);
        map.put("mensagem", mensagem);
        return map;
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