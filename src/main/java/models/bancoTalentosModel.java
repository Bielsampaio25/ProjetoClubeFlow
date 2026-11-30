package models;

import java.math.BigDecimal;

public class bancoTalentosModel {

    private Long atletaId;
    private String nome;
    private String iniciais;
    private String fotoUrl;
    private Integer idade;
    private String cidade;
    private String estado;
    private String posicao;
    private String categoria;
    private String caracteristicasTecnicas;
    private long xpTotal;
    private String nivelAtual;
    private BigDecimal indicadorEngajamento;
    private int scoreRelevancia;
    private int percentualCompatibilidade;

    public Long getAtletaId() {
        return atletaId;
    }

    public void setAtletaId(Long atletaId) {
        this.atletaId = atletaId;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
        this.iniciais = gerarIniciais(nome);
    }

    public String getIniciais() {
        if (this.iniciais == null || this.iniciais.isBlank()) {
            this.iniciais = gerarIniciais(this.nome);
        }
        return this.iniciais;
    }

    public void setIniciais(String iniciais) {
        this.iniciais = iniciais;
    }

    public String getFotoUrl() {
        return fotoUrl;
    }

    public void setFotoUrl(String fotoUrl) {
        this.fotoUrl = fotoUrl;
    }

    public Integer getIdade() {
        return idade;
    }

    public void setIdade(Integer idade) {
        this.idade = idade;
    }

    public String getCidade() {
        return cidade;
    }

    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getPosicao() {
        return posicao;
    }

    public void setPosicao(String posicao) {
        this.posicao = posicao;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getCaracteristicasTecnicas() {
        return caracteristicasTecnicas;
    }

    public void setCaracteristicasTecnicas(String caracteristicasTecnicas) {
        this.caracteristicasTecnicas = caracteristicasTecnicas;
    }

    public long getXpTotal() {
        return xpTotal;
    }

    public void setXpTotal(long xpTotal) {
        this.xpTotal = xpTotal;
    }

    public String getNivelAtual() {
        return nivelAtual;
    }

    public void setNivelAtual(String nivelAtual) {
        this.nivelAtual = nivelAtual;
    }

    public BigDecimal getIndicadorEngajamento() {
        return indicadorEngajamento;
    }

    public void setIndicadorEngajamento(BigDecimal indicadorEngajamento) {
        this.indicadorEngajamento = indicadorEngajamento;
    }

    public int getScoreRelevancia() {
        return scoreRelevancia;
    }

    public void setScoreRelevancia(int scoreRelevancia) {
        this.scoreRelevancia = scoreRelevancia;
    }

    public int getPercentualCompatibilidade() {
        return percentualCompatibilidade;
    }

    public void setPercentualCompatibilidade(int percentualCompatibilidade) {
        this.percentualCompatibilidade = percentualCompatibilidade;
    }

    private String gerarIniciais(String nomeCompleto) {
        if (nomeCompleto == null || nomeCompleto.isBlank()) {
            return "AT";
        }
        String[] partes = nomeCompleto.trim().split("\\s+");
        if (partes.length == 1) {
            return partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase();
        }
        String primeira = partes[0].substring(0, 1);
        String ultima = partes[partes.length - 1].substring(0, 1);
        return (primeira + ultima).toUpperCase();
    }
}
