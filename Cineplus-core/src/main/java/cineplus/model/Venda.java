package cineplus.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class Venda {

    private Integer id;
    private final LocalDateTime dataHora;
    private final Sessao sessao; 
    private final List<Assento> assentos;
    private final List<ItemVenda> itens;
    private final FormaPagamento formaPagamento;
    private final BigDecimal valorTotal;

    public Venda(LocalDateTime dataHora, Sessao sessao, List<Assento> assentos, List<ItemVenda> itens,
                 FormaPagamento formaPagamento, BigDecimal valorTotal) {
        this.dataHora = dataHora;
        this.sessao = sessao;
        this.assentos = new ArrayList<>(assentos);
        this.itens = new ArrayList<>(itens);
        this.formaPagamento = formaPagamento;
        this.valorTotal = valorTotal;
    }

    public Integer getId() {
        return id;
    }
    public void setId(Integer id) {
        this.id = id;
    }
    public LocalDateTime getDataHora() {
        return dataHora;
    }
    public Sessao getSessao() {
        return sessao;
    }
    public List<Assento> getAssentos() {
        return Collections.unmodifiableList(assentos);
    }
    public List<ItemVenda> getItens() {
        return Collections.unmodifiableList(itens);
    }
    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }
    public BigDecimal getValorTotal() {
        return valorTotal;
    }
    public String getStatusPagamento() {
        return "Finalizado (" + formaPagamento.getDescricao() + ")";
    }
}
