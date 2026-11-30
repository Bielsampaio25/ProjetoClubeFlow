package models;

public class usuarioClubeModel {

    private Long id;
    private Long clubeId;
    private String nomeUsuario;
    private String email;
    private String nivelAcesso;
    private boolean podeEditarInfo;
    private boolean podeGerenciarUsuarios;
    private boolean podeGerenciarNotificacoes;
    private boolean podeGerenciarPrivacidade;
    private boolean ativo = true;

    public usuarioClubeModel() {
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

    public String getNomeUsuario() {
        return nomeUsuario;
    }

    public void setNomeUsuario(String nomeUsuario) {
        this.nomeUsuario = nomeUsuario;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNivelAcesso() {
        return nivelAcesso;
    }

    public void setNivelAcesso(String nivelAcesso) {
        this.nivelAcesso = nivelAcesso;
    }

    public boolean isPodeEditarInfo() {
        return podeEditarInfo;
    }

    public void setPodeEditarInfo(boolean podeEditarInfo) {
        this.podeEditarInfo = podeEditarInfo;
    }

    public boolean isPodeGerenciarUsuarios() {
        return podeGerenciarUsuarios;
    }

    public void setPodeGerenciarUsuarios(boolean podeGerenciarUsuarios) {
        this.podeGerenciarUsuarios = podeGerenciarUsuarios;
    }

    public boolean isPodeGerenciarNotificacoes() {
        return podeGerenciarNotificacoes;
    }

    public void setPodeGerenciarNotificacoes(boolean podeGerenciarNotificacoes) {
        this.podeGerenciarNotificacoes = podeGerenciarNotificacoes;
    }

    public boolean isPodeGerenciarPrivacidade() {
        return podeGerenciarPrivacidade;
    }

    public void setPodeGerenciarPrivacidade(boolean podeGerenciarPrivacidade) {
        this.podeGerenciarPrivacidade = podeGerenciarPrivacidade;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}
