package br.cineplus.cineplus.web.controller;

import cineplus.Contexto;
import cineplus.exception.NegocioException;
import cineplus.model.Assento;
import cineplus.model.Carrinho;
import cineplus.model.FormaPagamento;
import cineplus.model.Venda;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vendas")
public class VendaController {

    public record PedidoVenda(Integer sessaoId, List<String> assentos,
                              Map<String, Integer> lanches, String forma) { }
    public record RespostaVenda(Integer id, BigDecimal total, String status) { }

    private final Contexto ctx;

    public VendaController(Contexto ctx) {
        this.ctx = ctx;
    }
    @PostMapping                            
    public RespostaVenda finalizar(@RequestBody PedidoVenda pedido) {
        Carrinho carrinho = pedido.sessaoId() == null
                ? ctx.carrinhos().novoCarrinhoSomenteLanches()
                : ctx.carrinhos().novoCarrinho(pedido.sessaoId());
        if (pedido.assentos() != null) {
            for (String codigo : pedido.assentos()) {
                ctx.carrinhos().selecionarAssento(carrinho, Assento.parse(codigo));
            }
        }
        if (pedido.lanches() != null) {
            pedido.lanches().forEach((nome, quantidade) -> {
                int qtd = quantidade == null ? 0 : quantidade;
                if (qtd < 0) {
                    throw new NegocioException("A quantidade não pode ser negativa!");
                }
                for (int i = 0; i < qtd; i++) {
                    ctx.carrinhos().adicionarProduto(carrinho, nome);
                }
            });
        }
        Venda venda = ctx.vendas().finalizar(carrinho, lerForma(pedido.forma()));
        return new RespostaVenda(venda.getId(), venda.getValorTotal(), venda.getStatusPagamento());
    }

    private static FormaPagamento lerForma(String texto) {
        if (texto == null) {
            return null; 
        }
        try {
            return FormaPagamento.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new NegocioException("Forma de pagamento inválida: " + texto);
        }
    }
}
