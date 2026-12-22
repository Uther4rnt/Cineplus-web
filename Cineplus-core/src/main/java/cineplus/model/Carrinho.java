package cineplus.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
public class Carrinho {

    private final Sessao sessao; 
    private final Set<Assento> assentos = new LinkedHashSet<>();
    private final Map<Integer, ItemVenda> itens = new LinkedHashMap<>();

    public Carrinho(Sessao sessao) {
        this.sessao = sessao;
    }
    public Sessao getSessao() {
        return sessao;
    }
    public List<Assento> getAssentos() {
        return Collections.unmodifiableList(new ArrayList<>(assentos));
    }
    public boolean contemAssento(Assento assento) {
        return assentos.contains(assento);
    }
    public void adicionarAssento(Assento assento) {
        assentos.add(assento);
    }
    public void removerAssento(Assento assento) {
        assentos.remove(assento);
    }
    public int quantidadeDe(Produto produto) {
        ItemVenda item = itens.get(produto.id());
        return item == null ? 0 : item.quantidade();
    }
    public void adicionarProduto(Produto produto) {
        itens.put(produto.id(), new ItemVenda(produto, quantidadeDe(produto) + 1));
    }
    public void removerProduto(Produto produto) {
        int atual = quantidadeDe(produto);
        if (atual <= 1) {
            itens.remove(produto.id());
        } else {
            itens.put(produto.id(), new ItemVenda(produto, atual - 1));
        }
    }
    public List<ItemVenda> getItens() {
        return Collections.unmodifiableList(new ArrayList<>(itens.values()));
    }
    public boolean estaVazio() {
        return assentos.isEmpty() && itens.isEmpty();
    }
}
