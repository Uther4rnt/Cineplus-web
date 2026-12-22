package cineplus.model;

import java.math.BigDecimal;
public record ItemVenda(Produto produto, int quantidade) {

    public BigDecimal subtotal() {
        return produto.preco().multiply(BigDecimal.valueOf(quantidade));
    }
}
