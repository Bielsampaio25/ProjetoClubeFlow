package models;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class rankingAtletaModel {

    private int colocacao;
    private Long atletaId;
    private String nomeAtleta;
    private String identificacaoAtleta;
    private Long clubeId;
    private String nomeClube;
    private String categoria;
    private String posicao;
    private long xpTotal;
    private String nivelAtual;
    private BigDecimal indicadorEngajamento;
    private LocalDateTime ultimaAtualizacaoGamificacao;

    public rankingAtletaModel() {
    }

    public int getColocacao() {
        return colocacao;
    }

    public void setColocacao(int colocacao) {
        this.colocacao = colocacao;
    }

    public Long getAtletaId() {
        return atletaId;
    }

    public void setAtletaId(Long atletaId) {
        this.atletaId = atletaId;
    }

    public String getNomeAtleta() {
        return nomeAtleta;
    }

    public void setNomeAtleta(String nomeAtleta) {
        this.nomeAtleta = nomeAtleta;
    }

    public String getIdentificacaoAtleta() {
        return identificacaoAtleta;
    }

    public void setIdentificacaoAtleta(String identificacaoAtleta) {
        this.identificacaoAtleta = identificacaoAtleta;
    }

    public Long getClubeId() {
        return clubeId;
    }

    public void setClubeId(Long clubeId) {
        this.clubeId = clubeId;
    }

    public String getNomeClube() {
        return nomeClube;
    }

    public void setNomeClube(String nomeClube) {
        this.nomeClube = nomeClube;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getPosicao() {
        return posicao;
    }

    public void setPosicao(String posicao) {
        this.posicao = posicao;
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

    public LocalDateTime getUltimaAtualizacaoGamificacao() {
        return ultimaAtualizacaoGamificacao;
    }

    public void setUltimaAtualizacaoGamificacao(LocalDateTime ultimaAtualizacaoGamificacao) {
        this.ultimaAtualizacaoGamificacao = ultimaAtualizacaoGamificacao;
    }
}