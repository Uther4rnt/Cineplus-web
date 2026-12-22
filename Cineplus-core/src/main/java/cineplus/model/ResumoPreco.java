package cineplus.model;

import java.math.BigDecimal;
public record ResumoPreco(BigDecimal ingressos, BigDecimal lanches) {

    public BigDecimal total() {
        return ingressos.add(lanches);
    }
}
