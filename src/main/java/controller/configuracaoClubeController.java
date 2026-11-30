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
import java.util.List;
import java.util.Map;
import models.configuracaoClubeModel;
import models.usuarioClubeModel;
import service.ConfiguracaoClubeService;
import dao.clubeDAO;

@WebServlet(name = "configuracaoClubeController", urlPatterns = {"/api/clube/configuracoes"})
public class configuracaoClubeController extends HttpServlet {

    private final ConfiguracaoClubeService service = new ConfiguracaoClubeService();
    private final Gson gson = new Gson();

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

        String recurso = req.getParameter("recurso");
        try {
            if ("usuarios".equalsIgnoreCase(recurso)) {
                List<usuarioClubeModel> usuarios = service.listarUsuarios(clubeId);
                escreverJson(resp, usuarios);
                return;
            }

            configuracaoClubeModel cfg = service.obterConfiguracao(clubeId);
            if (cfg == null) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                escreverJson(resp, erro("Clube não encontrado."));
                return;
            }
            escreverJson(resp, cfg);
        } catch (SQLException ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escreverJson(resp, erro("Erro ao consultar configurações no banco de dados."));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json;charset=UTF-8");
        Long clubeId = extrairClubeIdAutenticado(req.getSession(false));
        if (clubeId == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            escreverJson(resp, erro("Acesso restrito a contas de clube autenticadas."));
            return;
        }

        String recurso = req.getParameter("recurso");
        try {
            if ("permissao-usuario".equalsIgnoreCase(recurso)) {
                usuarioClubeModel usuario = gson.fromJson(lerCorpo(req), usuarioClubeModel.class);
                boolean atualizado = service.atualizarPermissoesUsuario(clubeId, usuario);
                if (!atualizado) {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    escreverJson(resp, erro("Usuário não encontrado para este clube."));
                    return;
                }
                escreverJson(resp, sucesso("Permissões do usuário atualizadas."));
                return;
            }

            configuracaoClubeModel cfg = gson.fromJson(lerCorpo(req), configuracaoClubeModel.class);
            service.salvarConfiguracao(clubeId, cfg);
            escreverJson(resp, sucesso("Configurações salvas com sucesso."));
        } catch (IllegalArgumentException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            escreverJson(resp, erro(ex.getMessage()));
        } catch (SQLException ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escreverJson(resp, erro("Erro ao salvar configurações no banco de dados."));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json;charset=UTF-8");
        Long clubeId = extrairClubeIdAutenticado(req.getSession(false));
        if (clubeId == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            escreverJson(resp, erro("Acesso restrito a contas de clube autenticadas."));
            return;
        }

        try {
            usuarioClubeModel novoUsuario = gson.fromJson(lerCorpo(req), usuarioClubeModel.class);
            usuarioClubeModel criado = service.adicionarUsuario(clubeId, novoUsuario);
            resp.setStatus(HttpServletResponse.SC_CREATED);
            escreverJson(resp, criado);
        } catch (IllegalArgumentException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            escreverJson(resp, erro(ex.getMessage()));
        } catch (SQLException ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escreverJson(resp, erro("Erro ao adicionar usuário ao clube."));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json;charset=UTF-8");
        Long clubeId = extrairClubeIdAutenticado(req.getSession(false));
        if (clubeId == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            escreverJson(resp, erro("Acesso restrito a contas de clube autenticadas."));
            return;
        }

        Long usuarioId = parseLong(req.getParameter("usuarioId"));
        try {
            boolean removido = service.removerUsuario(clubeId, usuarioId);
            if (!removido) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                escreverJson(resp, erro("Não foi possível remover o usuário (verifique se não é o responsável principal)."));
                return;
            }
            escreverJson(resp, sucesso("Usuário removido com sucesso."));
        } catch (IllegalArgumentException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            escreverJson(resp, erro(ex.getMessage()));
        } catch (SQLException ex) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            escreverJson(resp, erro("Erro ao remover usuário."));
        }
    }

    private Long extrairClubeIdAutenticado(HttpSession session) {
        if (session == null || session.getAttribute("email") == null) return null;
        String tipo = String.valueOf(session.getAttribute("tipoUsuario"));
        if (!"clube".equalsIgnoreCase(tipo)) return null;
        try { return new clubeDAO().buscarIdPorEmail(String.valueOf(session.getAttribute("email"))); }
        catch (SQLException ex) { return null; }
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
