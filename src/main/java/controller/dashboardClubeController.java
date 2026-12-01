package controller;

import com.google.gson.Gson;
import dao.clubeDAO;
import dao.dashboardClubeDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

@WebServlet("/api/dashboard-clube")
public class dashboardClubeController extends HttpServlet {

    private final dashboardClubeDAO dao = new dashboardClubeDAO();
    private final clubeDAO clubes = new clubeDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        HttpSession sessao = req.getSession(false);
        if (sessao == null || sessao.getAttribute("email") == null
                || !"clube".equalsIgnoreCase(String.valueOf(sessao.getAttribute("tipoUsuario")))) {
            erro(resp, HttpServletResponse.SC_UNAUTHORIZED, "Sessão de clube inválida.");
            return;
        }
        try {
            String email = String.valueOf(sessao.getAttribute("email"));
            if (clubes.buscarIdPorEmail(email) == null) {
                erro(resp, HttpServletResponse.SC_UNAUTHORIZED, "Clube não encontrado.");
                return;
            }
            resp.getWriter().write(gson.toJson(dao.buscarDados()));
        } catch (SQLException ex) {
            log("Erro SQL ao carregar painel do clube.", ex);
            erro(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Erro ao consultar dados do painel.");
        }
    }

    private void erro(HttpServletResponse resp, int status, String mensagem) throws IOException {
        resp.setStatus(status);
        resp.getWriter().write(gson.toJson(Map.of("sucesso", false, "mensagem", mensagem)));
    }
}
