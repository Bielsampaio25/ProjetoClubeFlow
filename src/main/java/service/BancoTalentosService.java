package service;

import dao.bancoTalentosDAO;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import models.bancoTalentosModel;

public class BancoTalentosService {

    private final bancoTalentosDAO dao;

    public BancoTalentosService() {
        this.dao = new bancoTalentosDAO();
    }

    public List<bancoTalentosModel> buscarTalentosFiltrados(
            String estado,
            String cidade,
            String posicao,
            String categoria,
            Integer idadeMin,
            Integer idadeMax,
            String atributoTecnico
    ) throws SQLException {

        List<bancoTalentosModel> todos = dao.listarTalentosComPontuacao();
        List<bancoTalentosModel> filtrados = new ArrayList<>();

        int criteriosAtivos = contarCriteriosAtivos(
                estado, cidade, posicao, categoria, idadeMin, idadeMax, atributoTecnico
        );

        for (bancoTalentosModel atleta : todos) {
            int matches = 0;
            boolean atendeObrigatorios = true;

            if (temTexto(estado)) {
                if (contemNormalizado(atleta.getEstado(), estado)) {
                    matches++;
                } else {
                    atendeObrigatorios = false;
                }
            }

            if (temTexto(cidade)) {
                if (contemNormalizado(atleta.getCidade(), cidade)) {
                    matches++;
                } else {
                    atendeObrigatorios = false;
                }
            }

            if (temTexto(posicao)) {
                if (contemNormalizado(atleta.getPosicao(), posicao)) {
                    matches++;
                } else {
                    atendeObrigatorios = false;
                }
            }

            if (temTexto(categoria)) {
                if (contemNormalizado(atleta.getCategoria(), categoria)) {
                    matches++;
                } else {
                    atendeObrigatorios = false;
                }
            }

            if (idadeMin != null || idadeMax != null) {
                Integer idade = atleta.getIdade();
                boolean okIdade = idade != null
                        && (idadeMin == null || idade >= idadeMin)
                        && (idadeMax == null || idade <= idadeMax);
                if (okIdade) {
                    matches++;
                } else {
                    atendeObrigatorios = false;
                }
            }

            if (temTexto(atributoTecnico)) {
                if (contemNormalizado(atleta.getCaracteristicasTecnicas(), atributoTecnico)) {
                    matches++;
                } else {
                    atendeObrigatorios = false;
                }
            }

            if (!atendeObrigatorios) {
                continue;
            }

            int compatibilidade = criteriosAtivos == 0
                    ? 100
                    : (int) Math.round((matches * 100.0) / criteriosAtivos);

            // Pontuação composta: compatibilidade/relevância + desempenho (XP e engajamento)
            long bonusXp = Math.min(atleta.getXpTotal() / 100L, 100L);
            int scoreRelevancia = (compatibilidade * 10) + (int) bonusXp;

            atleta.setPercentualCompatibilidade(compatibilidade);
            atleta.setScoreRelevancia(scoreRelevancia);
            filtrados.add(atleta);
        }

        filtrados.sort(
                Comparator.comparingInt(bancoTalentosModel::getScoreRelevancia).reversed()
                        .thenComparing(Comparator.comparingLong(bancoTalentosModel::getXpTotal).reversed())
                        .thenComparing(t -> t.getNome() == null ? "" : t.getNome())
        );

        return filtrados;
    }

    public Map<String, List<String>> obterOpcoesFiltros() throws SQLException {
        Map<String, List<String>> mapa = new HashMap<>();
        mapa.put("estados", dao.listarValoresDistintos("estado"));
        mapa.put("cidades", dao.listarValoresDistintos("cidade"));
        mapa.put("posicoes", dao.listarValoresDistintos("posicao"));
        mapa.put("categorias", dao.listarValoresDistintos("categoria"));
        return mapa;
    }

    private int contarCriteriosAtivos(
            String estado,
            String cidade,
            String posicao,
            String categoria,
            Integer idadeMin,
            Integer idadeMax,
            String atributoTecnico
    ) {
        int total = 0;
        if (temTexto(estado)) total++;
        if (temTexto(cidade)) total++;
        if (temTexto(posicao)) total++;
        if (temTexto(categoria)) total++;
        if (idadeMin != null || idadeMax != null) total++;
        if (temTexto(atributoTecnico)) total++;
        return total;
    }

    private boolean temTexto(String valor) {
        return valor != null && !valor.isBlank() && !"TODOS".equalsIgnoreCase(valor.trim());
    }

    private String normalizar(String valor) {
        return java.text.Normalizer.normalize(valor == null ? "" : valor.trim().toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private boolean contemNormalizado(String alvo, String filtro) {
        if (alvo == null || filtro == null) return false;
        String texto = normalizar(alvo);
        return java.util.Arrays.stream(filtro.split(",")).map(this::normalizar).filter(v -> !v.isEmpty()).allMatch(texto::contains);
    }
}
