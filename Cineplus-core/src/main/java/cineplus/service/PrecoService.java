package cineplus.service;

import cineplus.model.Carrinho;
import cineplus.model.ItemVenda;
import cineplus.model.ResumoPreco;
import java.math.BigDecimal;
import java.util.List;

public class PrecoService {

    public static final BigDecimal PRECO_INGRESSO = new BigDecimal("35.00");

    public BigDecimal valorIngressos(int quantidadeAssentos) {
        return PRECO_INGRESSO.multiply(BigDecimal.valueOf(quantidadeAssentos));
    }
    public BigDecimal valorLanches(List<ItemVenda> itens) {
        return itens.stream()
            .map(ItemVenda::subtotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    public ResumoPreco calcular(Carrinho carrinho) {
        return new ResumoPreco(
            valorIngressos(carrinho.getAssentos().size()),
            valorLanches(carrinho.getItens())
        );
    }
}
