package models;

public class configuracaoAtletaModel {

    private Long id;
    private Long atletaId;

    
    private String nome;
    private String email;
    private String telefone;
    private String cidade;
    private String estado;
    private String posicao;
    private String bio;

    
    private boolean notifNovasOportunidades = true;
    private boolean notifAtualizacaoCandidatura = true;
    private boolean notifNovosSeguidores = true;
    private boolean notifNovasMensagens = true;

   
    private String visibilidadePerfil = "PUBLICO";
    private boolean exibirContatoClubes = true;
    private boolean permitirMensagensClubes = true;
    private boolean autenticacaoDoisFatores = false;

    public configuracaoAtletaModel() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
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

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public boolean isNotifNovasOportunidades() {
        return notifNovasOportunidades;
    }

    public void setNotifNovasOportunidades(boolean notifNovasOportunidades) {
        this.notifNovasOportunidades = notifNovasOportunidades;
    }

    public boolean isNotifAtualizacaoCandidatura() {
        return notifAtualizacaoCandidatura;
    }

    public void setNotifAtualizacaoCandidatura(boolean notifAtualizacaoCandidatura) {
        this.notifAtualizacaoCandidatura = notifAtualizacaoCandidatura;
    }

    public boolean isNotifNovosSeguidores() {
        return notifNovosSeguidores;
    }

    public void setNotifNovosSeguidores(boolean notifNovosSeguidores) {
        this.notifNovosSeguidores = notifNovosSeguidores;
    }

    public boolean isNotifNovasMensagens() {
        return notifNovasMensagens;
    }

    public void setNotifNovasMensagens(boolean notifNovasMensagens) {
        this.notifNovasMensagens = notifNovasMensagens;
    }

    public String getVisibilidadePerfil() {
        return visibilidadePerfil;
    }

    public void setVisibilidadePerfil(String visibilidadePerfil) {
        this.visibilidadePerfil = visibilidadePerfil;
    }

    public boolean isExibirContatoClubes() {
        return exibirContatoClubes;
    }

    public void setExibirContatoClubes(boolean exibirContatoClubes) {
        this.exibirContatoClubes = exibirContatoClubes;
    }

    public boolean isPermitirMensagensClubes() {
        return permitirMensagensClubes;
    }

    public void setPermitirMensagensClubes(boolean permitirMensagensClubes) {
        this.permitirMensagensClubes = permitirMensagensClubes;
    }

    public boolean isAutenticacaoDoisFatores() {
        return autenticacaoDoisFatores;
    }

    public void setAutenticacaoDoisFatores(boolean autenticacaoDoisFatores) {
        this.autenticacaoDoisFatores = autenticacaoDoisFatores;
    }
}