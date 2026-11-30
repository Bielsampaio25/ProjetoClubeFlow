package service;

import dao.configuracaoAtletaDAO;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Set;
import models.configuracaoAtletaModel;

public class ConfiguracaoAtletaService {

    private static final Set<String> VISIBILIDADES_VALIDAS = Set.of(
            "PUBLICO",
            "SOMENTE_CLUBES",
            "PRIVADO"
    );

    private final configuracaoAtletaDAO dao;

    public ConfiguracaoAtletaService() {
        this.dao = new configuracaoAtletaDAO();
    }

    public configuracaoAtletaModel obterConfiguracao(Long atletaId) throws SQLException {
        return dao.buscarPorAtletaId(atletaId);
    }

    public void salvarConfiguracao(Long atletaId, configuracaoAtletaModel cfg) throws SQLException {
        if (cfg == null) {
            throw new IllegalArgumentException("Dados de configuração inválidos.");
        }
        if (cfg.getNome() == null || cfg.getNome().isBlank()
                || cfg.getEmail() == null || cfg.getEmail().isBlank()
                || cfg.getCidade() == null || cfg.getCidade().isBlank()
                || cfg.getEstado() == null || cfg.getEstado().isBlank()
                || cfg.getPosicao() == null || cfg.getPosicao().isBlank()) {
            throw new IllegalArgumentException("Preencha os campos obrigatórios: Nome, E-mail, Cidade, Estado e Posição.");
        }

        String vis = cfg.getVisibilidadePerfil() == null
                ? "PUBLICO"
                : cfg.getVisibilidadePerfil().trim().toUpperCase(Locale.ROOT);
        if (!VISIBILIDADES_VALIDAS.contains(vis)) {
            throw new IllegalArgumentException("Opção de visibilidade inválida.");
        }

        cfg.setAtletaId(atletaId);
        cfg.setNome(cfg.getNome().trim());
        cfg.setEmail(cfg.getEmail().trim().toLowerCase(Locale.ROOT));
        cfg.setTelefone(cfg.getTelefone() == null ? "" : cfg.getTelefone().trim());
        cfg.setCidade(cfg.getCidade().trim());
        cfg.setEstado(cfg.getEstado().trim());
        cfg.setPosicao(cfg.getPosicao().trim());
        cfg.setBio(cfg.getBio() == null ? "" : cfg.getBio().trim());
        cfg.setVisibilidadePerfil(vis);

        dao.salvarOuAtualizar(cfg);
    }
}