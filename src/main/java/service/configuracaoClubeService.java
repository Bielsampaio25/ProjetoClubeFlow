package service;

import dao.configuracaoClubeDAO;
import dao.usuarioClubeDAO;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import models.configuracaoClubeModel;
import models.usuarioClubeModel;

public class configuracaoClubeService {

    private static final Set<String> VISIBILIDADES_VALIDAS = Set.of(
            "PUBLICO",
            "RESTRITO_ATLETAS",
            "PRIVADO"
    );

    private static final Set<String> NIVEIS_VALIDOS = Set.of(
            "RESPONSAVEL_PRINCIPAL",
            "ADMINISTRADOR",
            "EDITOR"
    );

    private final configuracaoClubeDAO configuracaoDao;
    private final usuarioClubeDAO usuarioClubeDao;

    public configuracaoClubeService() {
        this.configuracaoDao = new configuracaoClubeDAO();
        this.usuarioClubeDao = new usuarioClubeDAO();
    }

    public configuracaoClubeModel obterConfiguracao(Long clubeId) throws SQLException {
        return configuracaoDao.buscarPorClubeId(clubeId);
    }

    public void salvarConfiguracao(Long clubeId, configuracaoClubeModel cfg) throws SQLException {
        if (cfg == null) {
            throw new IllegalArgumentException("Dados de configuração inválidos.");
        }
        if (cfg.getNome() == null || cfg.getNome().isBlank()
                || cfg.getResponsavel() == null || cfg.getResponsavel().isBlank()
                || cfg.getCidade() == null || cfg.getCidade().isBlank()
                || cfg.getEstado() == null || cfg.getEstado().isBlank()) {
            throw new IllegalArgumentException("Preencha todos os campos obrigatórios: Nome, Responsável, Cidade e Estado.");
        }

        String vis = cfg.getVisibilidadePerfil() == null
                ? "PUBLICO"
                : cfg.getVisibilidadePerfil().trim().toUpperCase(Locale.ROOT);
        if (!VISIBILIDADES_VALIDAS.contains(vis)) {
            throw new IllegalArgumentException("Nível de visibilidade do perfil inválido.");
        }

        cfg.setClubeId(clubeId);
        cfg.setNome(cfg.getNome().trim());
        cfg.setResponsavel(cfg.getResponsavel().trim());
        cfg.setCidade(cfg.getCidade().trim());
        cfg.setEstado(cfg.getEstado().trim());
        cfg.setBio(cfg.getBio() == null ? "" : cfg.getBio().trim());
        cfg.setVisibilidadePerfil(vis);

        configuracaoDao.salvarOuAtualizar(cfg);
    }

    public List<usuarioClubeModel> listarUsuarios(Long clubeId) throws SQLException {
        return usuarioClubeDao.listarPorClubeId(clubeId);
    }

    public usuarioClubeModel adicionarUsuario(Long clubeId, usuarioClubeModel usuario) throws SQLException {
        if (usuario.getNomeUsuario() == null || usuario.getNomeUsuario().isBlank()
                || usuario.getEmail() == null || usuario.getEmail().isBlank()) {
            throw new IllegalArgumentException("Informe o nome e o e-mail do usuário.");
        }

        String nivel = usuario.getNivelAcesso() == null
                ? "EDITOR"
                : usuario.getNivelAcesso().trim().toUpperCase(Locale.ROOT);
        if (!NIVEIS_VALIDOS.contains(nivel)) {
            throw new IllegalArgumentException("Nível de acesso inválido.");
        }

        usuario.setClubeId(clubeId);
        usuario.setNomeUsuario(usuario.getNomeUsuario().trim());
        usuario.setEmail(usuario.getEmail().trim().toLowerCase(Locale.ROOT));
        usuario.setNivelAcesso(nivel);
        usuario.setAtivo(true);

        if ("ADMINISTRADOR".equals(nivel) || "RESPONSAVEL_PRINCIPAL".equals(nivel)) {
            usuario.setPodeEditarInfo(true);
            usuario.setPodeGerenciarUsuarios(true);
            usuario.setPodeGerenciarNotificacoes(true);
            usuario.setPodeGerenciarPrivacidade(true);
        }

        usuarioClubeDao.adicionarUsuario(usuario);
        return usuario;
    }

    public boolean atualizarPermissoesUsuario(Long clubeId, usuarioClubeModel usuario) throws SQLException {
        if (usuario.getId() == null) {
            throw new IllegalArgumentException("ID do usuário é obrigatório.");
        }
        String nivel = usuario.getNivelAcesso() == null
                ? "EDITOR"
                : usuario.getNivelAcesso().trim().toUpperCase(Locale.ROOT);
        if (!NIVEIS_VALIDOS.contains(nivel)) {
            throw new IllegalArgumentException("Nível de acesso inválido.");
        }

        usuario.setClubeId(clubeId);
        usuario.setNivelAcesso(nivel);
        return usuarioClubeDao.atualizarPermissoes(usuario);
    }

    public boolean removerUsuario(Long clubeId, Long usuarioId) throws SQLException {
        if (usuarioId == null) {
            throw new IllegalArgumentException("ID do usuário é obrigatório.");
        }
        return usuarioClubeDao.removerUsuario(usuarioId, clubeId);
    }
}