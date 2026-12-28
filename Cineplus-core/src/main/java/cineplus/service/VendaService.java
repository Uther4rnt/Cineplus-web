package cineplus.service;

import cineplus.exception.NegocioException;
import cineplus.model.Assento;
import cineplus.model.Carrinho;
import cineplus.model.FormaPagamento;
import cineplus.model.ItemVenda;
import cineplus.model.ResumoPreco;
import cineplus.model.Sessao;
import cineplus.model.Venda;
import cineplus.repository.EstoqueRepository;
import cineplus.repository.TransacaoManager;
import cineplus.repository.VendaRepository;
import java.time.Clock;
import java.time.LocalDateTime;

public class VendaService {

    private final VendaRepository vendas;
    private final EstoqueRepository estoque;
    private final AssentoService assentos;
    private final PrecoService precos;
    private final TransacaoManager transacao;
    private final Clock relogio;

    public VendaService(VendaRepository vendas, EstoqueRepository estoque, AssentoService assentos,
                        PrecoService precos, TransacaoManager transacao, Clock relogio) {
        this.vendas = vendas;
        this.estoque = estoque;
        this.assentos = assentos;
        this.precos = precos;
        this.transacao = transacao;
        this.relogio = relogio;
    }
    public Venda finalizar(Carrinho carrinho, FormaPagamento formaPagamento) {
        if (carrinho == null || carrinho.estaVazio()) {
            throw new NegocioException("O carrinho está vazio.");
        }
        if (formaPagamento == null) {
            throw new NegocioException("Selecione uma forma de pagamento antes de finalizar!");
        }
        if (!carrinho.getAssentos().isEmpty() && carrinho.getSessao() == null) {
            throw new NegocioException("Há assentos no carrinho, mas nenhuma sessão foi escolhida.");
        }

        ResumoPreco resumo = precos.calcular(carrinho);
        Venda venda = new Venda(
            LocalDateTime.now(relogio),
            carrinho.getSessao(),
            carrinho.getAssentos(),
            carrinho.getItens(),
            formaPagamento,
            resumo.total()
        );
        return transacao.executar(() -> {
            revalidar(carrinho);
            vendas.salvar(venda);
            for (ItemVenda item : venda.getItens()) {
                estoque.baixar(item.produto().id(), item.quantidade());
            }
            return venda;
        });
    }
    private void revalidar(Carrinho carrinho) {
        Sessao sessao = carrinho.getSessao();
        if (sessao != null && sessao.jaIniciada(LocalDateTime.now(relogio))) {
            throw new NegocioException("Esta sessão já começou; a venda de ingressos foi encerrada.");
        }
        for (Assento assento : carrinho.getAssentos()) {
            assentos.validarExiste(carrinho.getSessao(), assento);
            assentos.validarDisponivel(carrinho.getSessao().id(), assento);
        }
        for (ItemVenda item : carrinho.getItens()) {
            if (estoque.quantidadeDisponivel(item.produto().id()) < item.quantidade()) {
                throw new NegocioException("Estoque insuficiente para " + item.produto().nome() + "!");
            }
        }
    }
}
