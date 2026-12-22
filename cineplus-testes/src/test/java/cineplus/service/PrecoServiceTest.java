package cineplus.service;

import static org.junit.Assert.assertEquals;

import cineplus.model.Assento;
import cineplus.model.Carrinho;
import cineplus.model.ItemVenda;
import cineplus.model.Produto;
import cineplus.model.ResumoPreco;
import java.math.BigDecimal;
import java.util.List;
import org.junit.Test;

public class PrecoServiceTest {

    private final PrecoService precos = new PrecoService();
    private final Produto pipocaGrande = new Produto(1, "Pipoca Grande", new BigDecimal("20.00"));
    private final Produto refriMedio = new Produto(4, "Refri Médio", new BigDecimal("7.00"));

    private static void assertValor(String esperado, BigDecimal real) {
        assertEquals("esperado " + esperado + " mas foi " + real,
            0, new BigDecimal(esperado).compareTo(real));
    }
    @Test
    public void umIngressoCustaTrintaECincoReais() {
        assertValor("35.00", precos.valorIngressos(1));
    }
    @Test
    public void ingressosSaoMultiplicadosPelaQuantidadeDeAssentos() {
        assertValor("70.00", precos.valorIngressos(2));
        assertValor("105.00", precos.valorIngressos(3));
    }
    @Test
    public void lanchesSomamPrecoVezesQuantidade() {
        List<ItemVenda> itens = List.of(new ItemVenda(pipocaGrande, 2), new ItemVenda(refriMedio, 1));
        assertValor("47.00", precos.valorLanches(itens));
    }
    @Test
    public void carrinhoComDoisAssentosEUmaPipocaCusta90() {
        Carrinho carrinho = new Carrinho(null);
        carrinho.adicionarAssento(Assento.parse("A1"));
        carrinho.adicionarAssento(Assento.parse("A2"));
        carrinho.adicionarProduto(pipocaGrande);

        ResumoPreco resumo = precos.calcular(carrinho);

        assertValor("70.00", resumo.ingressos());
        assertValor("20.00", resumo.lanches());
        assertValor("90.00", resumo.total());
    }
}
