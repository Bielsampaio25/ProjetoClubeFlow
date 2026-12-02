package controller;

import dao.clubeDAO;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.sql.SQLException;
import java.util.Map;

@WebServlet("/perfilClube")
public class perfilClubeController extends HttpServlet {

    private final clubeDAO dao = new clubeDAO();
    private final Gson gson = new Gson();

    private String emailClube(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("email") == null
                || !"clube".equalsIgnoreCase(String.valueOf(session.getAttribute("tipoUsuario")))) {
            return null;
        }
        return session.getAttribute("email").toString();
    }

    private void preparar(HttpServletResponse response) {
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
    }

    private void erro(HttpServletResponse response, int status, String mensagem) throws IOException {
        response.setStatus(status);
        response.getWriter().write(gson.toJson(Map.of("sucesso", false, "erro", mensagem)));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        preparar(response);
        String email = emailClube(request);
        if (email == null) {
            erro(response, 401, "Faça login como clube.");
            return;
        }
        try {
            Long id = dao.buscarIdPorEmail(email);
            Map<String, Object> dados = id == null ? Map.of() : dao.buscarPerfilClubeCompleto(id);
            if (dados.isEmpty()) {
                erro(response, 404, "Clube não encontrado.");
                return;
            }
            response.getWriter().write(gson.toJson(dados));
        } catch (SQLException e) {
            getServletContext().log("Erro ao consultar perfil do clube", e);
            erro(response, 500, "Erro ao buscar dados do clube.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        preparar(response);
        String email = emailClube(request);
        if (email == null) {
            erro(response, 401, "Faça login como clube.");
            return;
        }
        String tipo = request.getContentType();
        if (tipo == null || !tipo.split(";", 2)[0].trim().equalsIgnoreCase("application/json")) {
            erro(response, 415, "Envie os dados em JSON.");
            return;
        }
        try {
            // O clube é identificado pela sessão, nunca pelo ID recebido do navegador.
            // Limita também requisições sem Content-Length (transferência chunked).
            StringBuilder corpo = new StringBuilder();
            char[] buffer = new char[8192];
            int lidos;
            var leitor = request.getReader();
            while ((lidos = leitor.read(buffer)) != -1) {
                if (corpo.length() + lidos > 3 * 1024 * 1024) {
                    erro(response, 413, "Formulário muito grande.");
                    return;
                }
                corpo.append(buffer, 0, lidos);
            }
            JsonElement elemento = JsonParser.parseString(corpo.toString());
            if (!elemento.isJsonObject()) {
                erro(response, 400, "Dados do formulário inválidos.");
                return;
            }
            JsonObject dados = elemento.getAsJsonObject();
            String nome = campo(dados, "nomeClube", 100, true);
            String divisao = campo(dados, "divisao", 50, true);
            String cidade = campo(dados, "cidade", 80, true);
            String estado = campo(dados, "estado", 50, true);
            String responsavel = campo(dados, "responsavel", 100, true);
            String cargo = campo(dados, "cargo", 100, true);
            String bio = campo(dados, "bio", 500, false);
            byte[] foto = validarFoto(dados);
            Long id = dao.buscarIdPorEmail(email);
            if (id == null || !dao.atualizarPerfilClube(id, nome, divisao, cidade,
                    estado, responsavel, cargo, bio, foto)) {
                erro(response, 404, "Clube não encontrado.");
                return;
            }
            response.getWriter().write(gson.toJson(Map.of("sucesso", true,
                    "mensagem", "Perfil atualizado com sucesso!")));
        } catch (JsonParseException e) {
            erro(response, 400, "JSON inválido.");
        } catch (IllegalArgumentException e) {
            erro(response, 400, e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Erro ao atualizar perfil do clube", e);
            erro(response, 500, "Não foi possível salvar o perfil do clube.");
        }
    }

    private byte[] validarFoto(JsonObject dados) {
        if (!dados.has("fotoPerfil")) return null; // mantém a foto atual
        JsonElement valor = dados.get("fotoPerfil");
        if (!valor.isJsonPrimitive() || !valor.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Foto inválida.");
        }
        String url = valor.getAsString();
        boolean png = url.startsWith("data:image/png;base64,");
        boolean jpeg = url.startsWith("data:image/jpeg;base64,");
        if (!png && !jpeg) throw new IllegalArgumentException("Envie uma foto JPG ou PNG.");
        String base64 = url.substring(url.indexOf(',') + 1);
        if (base64.length() > ((2 * 1024 * 1024 + 2) / 3) * 4) {
            throw new IllegalArgumentException("A foto deve ter até 2 MB.");
        }
        byte[] bytes;
        try { bytes = Base64.getDecoder().decode(base64); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("Foto inválida."); }
        if (bytes.length == 0 || bytes.length > 2 * 1024 * 1024) {
            throw new IllegalArgumentException("A foto deve ter até 2 MB.");
        }
        try (var entrada = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
            if (!leitores.hasNext()) throw new IllegalArgumentException("Imagem inválida.");
            ImageReader reader = leitores.next();
            try {
                String formato = reader.getFormatName();
                if ((png && !"png".equalsIgnoreCase(formato)) ||
                    (jpeg && !"jpeg".equalsIgnoreCase(formato) && !"jpg".equalsIgnoreCase(formato))) {
                    throw new IllegalArgumentException("O formato real da imagem não corresponde ao tipo informado.");
                }
                reader.setInput(entrada, true, true);
                int largura = reader.getWidth(0), altura = reader.getHeight(0);
                if (largura <= 0 || altura <= 0 || largura > 4096 || altura > 4096 || (long) largura * altura > 8000000) {
                    throw new IllegalArgumentException("A foto deve ter até 4096 pixels por lado e 8 megapixels.");
                }
                if (reader.read(0) == null) throw new IllegalArgumentException("Imagem inválida.");
            } finally { reader.dispose(); }
        } catch (IOException e) {
            throw new IllegalArgumentException("Não foi possível ler a imagem.");
        }
        return bytes;
    }

    private String campo(JsonObject dados, String chave, int limite, boolean obrigatorio) {
        JsonElement valor = dados.get(chave);
        if (valor == null || !valor.isJsonPrimitive() || !valor.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Campo inválido ou ausente: " + chave);
        }
        String texto = valor.getAsString().strip();
        if ((obrigatorio && texto.isEmpty()) || texto.length() > limite) {
            throw new IllegalArgumentException("Verifique o campo " + chave + " (máximo de " + limite + " caracteres).");
        }
        return texto;
    }
}

