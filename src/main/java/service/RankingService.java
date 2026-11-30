package service;

import dao.rankingDAO;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import models.rankingAtletaModel;

public class RankingService {

    private static final int LIMITE_PADRAO = 100;
    private static final int LIMITE_MAXIMO = 500;

    private final rankingDAO rankingDao;

    public RankingService() {
        this.rankingDao = new rankingDAO();
    }

    public List<rankingAtletaModel> buscarClassificacao(
            Long clubeIdAutenticado,
            String tipoFiltro,
            String categoria,
            String posicao,
            Integer limite,
            Integer offset
    ) throws SQLException {

        String filtroNormalizado = tipoFiltro == null
                ? "GERAL"
                : tipoFiltro.trim().toUpperCase(Locale.ROOT);

        boolean apenasDoClube = "DO_CLUBE".equals(filtroNormalizado) || "CLUBE".equals(filtroNormalizado);
        String categoriaFiltro = "POR_CATEGORIA".equals(filtroNormalizado) || categoria != null
                ? categoria
                : null;
        String posicaoFiltro = "POR_POSICAO".equals(filtroNormalizado) || posicao != null
                ? posicao
                : null;

        int limiteSeguro = (limite == null || limite <= 0)
                ? LIMITE_PADRAO
                : Math.min(limite, LIMITE_MAXIMO);
        int offsetSeguro = (offset == null || offset < 0) ? 0 : offset;

        return rankingDao.consultarRanking(
                clubeIdAutenticado,
                apenasDoClube,
                categoriaFiltro,
                posicaoFiltro,
                limiteSeguro,
                offsetSeguro
        );
    }

    public Map<String, List<String>> obterOpcoesFiltros() throws SQLException {
        Map<String, List<String>> opcoes = new HashMap<>();
        opcoes.put("categorias", rankingDao.listarCategoriasDisponiveis());
        opcoes.put("posicoes", rankingDao.listarPosicoesDisponiveis());
        return opcoes;
    }
}