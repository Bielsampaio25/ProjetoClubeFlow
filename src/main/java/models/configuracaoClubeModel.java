package models;

public class configuracaoClubeModel {

    private Long id;
    private Long clubeId;

    // 2. Informações do clube
    private String nome;
    private String responsavel;
    private String cidade;
    private String estado;
    private String bio;

    // 3. Gerenciamento de notificações (padrão = true)
    private boolean notifNovosTalentos = true;
    private boolean notifNovosInteresses = true;
    private boolean notifNovosSeguidores = true;
    private boolean notifNovasMensagens = true;

    // 5. Privacidade e segurança
    private String visibilidadePerfil = "PUBLICO";
    private boolean exibirDadosContato = true;
    private boolean permitirMensagensExternas = true;
    private boolean permitirPedidosSeguidor = true;
    private boolean autenticacaoDoisFatores = false;

    public configuracaoClubeModel() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClubeId() {
        return clubeId;
    }

    public void setClubeId(Long clubeId) {
        this.clubeId = clubeId;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getResponsavel() {
        return responsavel;
    }

    public void setResponsavel(String responsavel) {
        this.responsavel = responsavel;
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

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public boolean isNotifNovosTalentos() {
        return notifNovosTalentos;
    }

    public void setNotifNovosTalentos(boolean notifNovosTalentos) {
        this.notifNovosTalentos = notifNovosTalentos;
    }

    public boolean isNotifNovosInteresses() {
        return notifNovosInteresses;
    }

    public void setNotifNovosInteresses(boolean notifNovosInteresses) {
        this.notifNovosInteresses = notifNovosInteresses;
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

    public boolean isExibirDadosContato() {
        return exibirDadosContato;
    }

    public void setExibirDadosContato(boolean exibirDadosContato) {
        this.exibirDadosContato = exibirDadosContato;
    }

    public boolean isPermitirMensagensExternas() {
        return permitirMensagensExternas;
    }

    public void setPermitirMensagensExternas(boolean permitirMensagensExternas) {
        this.permitirMensagensExternas = permitirMensagensExternas;
    }

    public boolean isPermitirPedidosSeguidor() {
        return permitirPedidosSeguidor;
    }

    public void setPermitirPedidosSeguidor(boolean permitirPedidosSeguidor) {
        this.permitirPedidosSeguidor = permitirPedidosSeguidor;
    }

    public boolean isAutenticacaoDoisFatores() {
        return autenticacaoDoisFatores;
    }

    public void setAutenticacaoDoisFatores(boolean autenticacaoDoisFatores) {
        this.autenticacaoDoisFatores = autenticacaoDoisFatores;
    }
}
