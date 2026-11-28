package controller;


import dao.dashboardAtletaDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import com.google.gson.Gson;

@WebServlet("/api/dashboard-atleta")
public class dashboardAtletaController extends HttpServlet {

    private final dashboardAtletaDAO dao = new dashboardAtletaDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");

        HttpSession sessao = request.getSession(false);
        if (sessao == null || sessao.getAttribute("email") == null
                || sessao.getAttribute("tipoUsuario") == null
                || !"atleta".equalsIgnoreCase(String.valueOf(sessao.getAttribute("tipoUsuario")))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(gson.toJson(Map.of(
                    "sucesso", false,
                    "mensagem", "Sessão de atleta inválida.")));
            return;
        }

        String email = String.valueOf(sessao.getAttribute("email"));
        try {
            Map<String, Object> dados = dao.buscarDados(email);
            if (dados == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write(gson.toJson(Map.of(
                        "sucesso", false,
                        "mensagem", "Atleta não encontrado.")));
                return;
            }
            response.getWriter().write(gson.toJson(dados));
        } catch (SQLException e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(gson.toJson(Map.of(
                    "sucesso", false,
                    "mensagem", "Erro ao consultar os dados do painel.")));
        }
    }
}
