package cineplus.teste;

import cineplus.exception.NegocioException;
import cineplus.exception.PersistenciaException;
import cineplus.model.Assento;
import cineplus.model.Filme;
import cineplus.model.ItemEstoque;
import cineplus.model.Produto;
import cineplus.model.ResumoVenda;
import cineplus.model.Sessao;
import cineplus.model.Venda;
import cineplus.repository.AssentoRepository;
import cineplus.repository.EstoqueRepository;
import cineplus.repository.FilmeRepository;
import cineplus.repository.ProdutoRepository;
import cineplus.repository.SessaoRepository;
import cineplus.repository.VendaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


public class BancoEmMemoria implements FilmeRepository, SessaoRepository, ProdutoRepository,
        EstoqueRepository, AssentoRepository, VendaRepository {

    private final Map<Integer, Sessao> sessoes = new LinkedHashMap<>();
    private final Map<Integer, Produto> produtos = new LinkedHashMap<>();
    private final Map<Integer, Integer> estoque = new HashMap<>();
    private final Map<Integer, Set<Assento>> ocupados = new HashMap<>();
    private final List<Venda> vendas = new ArrayList<>();
    private final List<Filme> filmes = new ArrayList<>();
    private int proximoId = 1;

    public boolean falharAoSalvarVenda;

    public Produto cadastrarProduto(String nome, String preco, int quantidade) {
        Produto p = new Produto(proximoId++, nome, new BigDecimal(preco));
        produtos.put(p.id(), p);
        estoque.put(p.id(), quantidade);
        return p;
    }

    public Sessao cadastrarSessao(String titulo, int sala, String horario) {
        return cadastrarSessao(titulo, sala, LocalDateTime.of(LocalDate.of(2026, 6, 8), LocalTime.parse(horario)));
    }

    public Sessao cadastrarSessao(String titulo, int sala, LocalDateTime dataHora) {
        Filme f = salvar(new Filme(null, titulo, "Drama", "120"));
        return salvar(new Sessao(null, f, sala, dataHora, Sessao.STATUS_DISPONIVEL));
    }

    public void ocupar(int idSessao, Assento assento) {
        ocupados.computeIfAbsent(idSessao, k -> new HashSet<>()).add(assento);
    }

    public int quantidadeEmEstoque(String nomeProduto) {
        return produtos.values().stream().filter(p -> p.nome().equals(nomeProduto))
            .mapToInt(p -> estoque.get(p.id())).findFirst().orElse(-1);
    }

    public List<Venda> vendas() {
        return vendas;
    }

    public List<Filme> filmes() {
        return filmes;
    }

    @Override
    public Filme salvar(Filme filme) {
        Filme salvo = new Filme(proximoId++, filme.titulo(), filme.genero(), filme.duracao());
        filmes.add(salvo);
        return salvo;
    }

    @Override
    public List<Filme> listarFilmes() {
        return filmes.stream().sorted(Comparator.comparing(Filme::titulo)).toList();
    }

    @Override
    public Optional<Filme> buscarFilmePorId(int idFilme) {
        return filmes.stream().filter(f -> f.id() == idFilme).findFirst();
    }

    @Override
    public void atualizarFilme(Filme filme) {
        filmes.replaceAll(f -> f.id().equals(filme.id()) ? filme : f);
        sessoes.replaceAll((id, s) -> s.filme().id().equals(filme.id())
            ? new Sessao(s.id(), filme, s.sala(), s.dataHora(), s.status()) : s);
    }


    @Override
    public Sessao salvar(Sessao sessao) {
        Sessao salva = new Sessao(proximoId++, sessao.filme(), sessao.sala(), sessao.dataHora(), sessao.status());
        sessoes.put(salva.id(), salva);
        return salva;
    }

    @Override
    public List<Sessao> listarAtivas() {
        return sessoes.values().stream().filter(s -> !s.estaCancelada()).toList();
    }

    @Override
    public Optional<Sessao> buscarPorId(int idSessao) {
        return Optional.ofNullable(sessoes.get(idSessao));
    }

    @Override
    public void atualizarStatus(int idSessao, String novoStatus) {
        Sessao s = sessoes.get(idSessao);
        sessoes.put(idSessao, new Sessao(s.id(), s.filme(), s.sala(), s.dataHora(), novoStatus));
    }

    @Override
    public void atualizarSalaEDataHora(int idSessao, int sala, LocalDateTime dataHora) {
        Sessao s = sessoes.get(idSessao);
        sessoes.put(idSessao, new Sessao(s.id(), s.filme(), sala, dataHora, s.status()));
    }
    @Override
    public Optional<Produto> buscarPorNome(String nome) {
        return produtos.values().stream().filter(p -> p.nome().equals(nome)).findFirst();
    }
    @Override
    public List<ItemEstoque> listar() {
        return produtos.values().stream().map(p -> new ItemEstoque(p, estoque.get(p.id()))).toList();
    }
    @Override
    public int quantidadeDisponivel(int idProduto) {
        return estoque.getOrDefault(idProduto, 0);
    }
    @Override
    public void definirQuantidade(int idProduto, int novaQuantidade) {
        if (!estoque.containsKey(idProduto)) {
            throw new NegocioException("Produto sem registro de estoque: " + idProduto);
        }
        estoque.put(idProduto, novaQuantidade);
    }
    @Override
    public void baixar(int idProduto, int quantidade) {
        if (estoque.getOrDefault(idProduto, 0) < quantidade) {
            throw new NegocioException("Estoque insuficiente para o produto " + idProduto + "!");
        }
        estoque.put(idProduto, estoque.get(idProduto) - quantidade);
    }

    @Override
    public Set<Assento> listarOcupados(int idSessao) {
        return new HashSet<>(ocupados.getOrDefault(idSessao, Set.of()));
    }
    @Override
    public void salvar(Venda venda) {
        if (falharAoSalvarVenda) {
            throw new PersistenciaException("Falha simulada ao gravar a venda", new RuntimeException("teste"));
        }
        venda.setId(proximoId++);
        vendas.add(venda);
        if (venda.getSessao() != null) {
            venda.getAssentos().forEach(a -> ocupar(venda.getSessao().id(), a));
        }
    }
    @Override
    public List<ResumoVenda> listarResumos() {
        List<ResumoVenda> resumos = new ArrayList<>();
        for (int i = vendas.size() - 1; i >= 0; i--) {
            Venda v = vendas.get(i);
            Sessao s = v.getSessao();
            resumos.add(new ResumoVenda(v.getDataHora(),
                s == null ? null : s.filme().titulo(),
                s == null ? null : s.horario(),
                s == null ? null : s.sala(),
                v.getAssentos(), v.getValorTotal(), v.getStatusPagamento()));
        }
        return resumos;
    }
}
