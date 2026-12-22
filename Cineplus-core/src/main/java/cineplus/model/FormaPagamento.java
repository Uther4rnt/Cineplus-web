package cineplus.model;
public enum FormaPagamento {
    DEBITO("Débito"),
    CREDITO("Crédito"),
    PIX("Pix"),
    DINHEIRO("Dinheiro");
    private final String descricao;
    FormaPagamento(String descricao) {
        this.descricao = descricao;
    }
    public String getDescricao() {
        return descricao;
    }
}
