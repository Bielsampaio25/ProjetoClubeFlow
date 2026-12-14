
package controller;
import service.PlanosService;
import service.PlanosService.Bloqueio; 

import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import models.bancoTalentosModel;
import service.BancoTalentosService;
import dao.clubeDAO;
import dao.bancoTalentosDAO;

@WebServlet(
    name = "bancoTalentosController",
    urlPatterns = {"/api/clube/banco-talentos"}
)
public class bancoTalentosController extends HttpServlet {

    private final BancoTalentosService service = new BancoTalentosService();
    private final bancoTalentosDAO dao = new bancoTalentosDAO();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(
            HttpServletRequest req,
            HttpServletResponse resp
    ) throws ServletException, IOException {

        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");

        if (!estaAutenticadoComoClube(req.getSession(false))) {

            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            escreverJson(
                resp,
                erro("Acesso restrito a contas de clube autenticadas.")
            );

            return;
        }

        String acao = req.getParameter("acao");

        try {
            var contaPlano = PlanosService.conta(req,"CLUBE");
            boolean start = PlanosService.plano(contaPlano) == PlanosService.Plano.START;

            if ("filtros".equalsIgnoreCase(acao)) {

                var opcoes = service.obterOpcoesFiltros();
                if (start) { opcoes = new HashMap<>(opcoes); opcoes.remove("posicoes"); opcoes.remove("categorias"); }
                escreverJson(resp, opcoes);
                return;
            }

            if ("perfil".equalsIgnoreCase(acao)) {

                Integer atletaId = parseInt(req.getParameter("id"));

                if (atletaId == null || atletaId <= 0) {

                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                    escreverJson(
                        resp,
                        erro("ID do atleta inválido.")
                    );

                    return;
                }

                Map<String, Object> perfil =
                        dao.buscarPerfilTalento(atletaId);

                if (perfil.isEmpty()) {

                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);

                    escreverJson(
                        resp,
                        erro("Atleta não encontrado.")
                    );

                    return;
                }

                escreverJson(resp, perfil);
                return;
            }

            String estado = req.getParameter("estado");
            String cidade = req.getParameter("cidade");
            String posicao = req.getParameter("posicao");
            String categoria = req.getParameter("categoria");

            Integer idadeMin = parseInt(req.getParameter("idadeMin"));
            Integer idadeMax = parseInt(req.getParameter("idadeMax"));

            String atributoTecnico = req.getParameter("atributo");

            if (start && (PlanosService.filtro(posicao) || PlanosService.filtro(categoria) || idadeMin != null || idadeMax != null || PlanosService.filtro(atributoTecnico))) {
                throw new Bloqueio(403,"Filtros avançados disponíveis no Clube Pro ou Elite.");
            }
            if (start) { posicao=null; categoria=null; idadeMin=null; idadeMax=null; atributoTecnico=null; }
            List<bancoTalentosModel> talentos =
                    service.buscarTalentosFiltrados(
                        estado,
                        cidade,
                        posicao,
                        categoria,
                        idadeMin,
                        idadeMax,
                        atributoTecnico
                    );

            Map<String, Object> resposta = new HashMap<>();

            resposta.put("sucesso", true);
            resposta.put("total", talentos.size());
            resposta.put("talentos", talentos);

            escreverJson(resp, resposta);

        } catch (Bloqueio ex) {
            PlanosService.erro(resp,ex);
        } catch (SQLException ex) {

            log("Erro SQL ao consultar banco de talentos.", ex);

            resp.setStatus(
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            escreverJson(
                resp,
                erro("Erro ao consultar cadastros e pontuação do ranking.")
            );

        } catch (Exception ex) {

            log("Erro inesperado no banco de talentos.", ex);

            resp.setStatus(
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            escreverJson(
                resp,
                erro("Erro interno ao carregar banco de talentos.")
            );
        }
    }

    private boolean estaAutenticadoComoClube(HttpSession session) {

        if (session == null || session.getAttribute("email") == null) {
            return false;
        }

        String tipo = String.valueOf(
            session.getAttribute("tipoUsuario")
        );

        if (!"clube".equalsIgnoreCase(tipo)) {
            return false;
        }

        try {

            return new clubeDAO().buscarIdPorEmail(
                String.valueOf(session.getAttribute("email"))
            ) != null;

        } catch (SQLException ex) {

            log("Erro ao verificar autenticação do clube.", ex);
            return false;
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

    private void escreverJson(
            HttpServletResponse resp,
            Object payload
    ) throws IOException {

        try (PrintWriter out = resp.getWriter()) {

            out.print(gson.toJson(payload));
            out.flush();
        }
    }
}