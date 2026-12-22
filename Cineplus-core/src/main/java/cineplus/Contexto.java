package cineplus;

import cineplus.config.Configuracao;
import cineplus.config.ConnectionFactory;
import cineplus.jdbc.ConexaoJdbc;
import cineplus.jdbc.JdbcAssentoRepository;
import cineplus.jdbc.JdbcEstoqueRepository;
import cineplus.jdbc.JdbcFilmeRepository;
import cineplus.jdbc.JdbcProdutoRepository;
import cineplus.jdbc.JdbcSessaoRepository;
import cineplus.jdbc.JdbcVendaRepository;
import cineplus.repository.AssentoRepository;
import cineplus.repository.EstoqueRepository;
import cineplus.repository.FilmeRepository;
import cineplus.repository.ProdutoRepository;
import cineplus.repository.SessaoRepository;
import cineplus.repository.TransacaoManager;
import cineplus.repository.VendaRepository;
import cineplus.service.AssentoService;
import cineplus.service.AutenticacaoService;
import cineplus.service.CarrinhoService;
import cineplus.service.EstoqueService;
import cineplus.service.PrecoService;
import cineplus.service.RelatorioService;
import cineplus.service.SessaoService;
import cineplus.service.VendaService;
import java.time.Clock;

public final class Contexto {

    private final AutenticacaoService autenticacao;
    private final SessaoService sessoes;
    private final EstoqueService estoque;
    private final AssentoService assentos;
    private final CarrinhoService carrinhos;
    private final VendaService vendas;
    private final RelatorioService relatorio;
    private final PrecoService precos;

    public Contexto(TransacaoManager transacao, FilmeRepository filmes, SessaoRepository sessoes,
                    ProdutoRepository produtos, EstoqueRepository estoque, AssentoRepository assentos,
                    VendaRepository vendas, Clock relogio, String usuarioAdmin, String senhaAdmin) {
        this.precos = new PrecoService();
        this.assentos = new AssentoService(assentos);
        this.autenticacao = new AutenticacaoService(usuarioAdmin, senhaAdmin);
        this.sessoes = new SessaoService(filmes, sessoes, assentos, transacao, relogio);
        this.estoque = new EstoqueService(estoque);
        this.carrinhos = new CarrinhoService(sessoes, produtos, estoque, this.assentos, relogio);
        this.vendas = new VendaService(vendas, estoque, this.assentos, precos, transacao, relogio);
        this.relatorio = new RelatorioService(vendas);
    }
    public static Contexto jdbc(Configuracao configuracao) {
        ConexaoJdbc conexao = new ConexaoJdbc(new ConnectionFactory(configuracao));
        JdbcAssentoRepository assentos = new JdbcAssentoRepository(conexao);
        return new Contexto(
            conexao,
            new JdbcFilmeRepository(conexao),
            new JdbcSessaoRepository(conexao),
            new JdbcProdutoRepository(conexao),
            new JdbcEstoqueRepository(conexao),
            assentos,
            new JdbcVendaRepository(conexao, assentos),
            Clock.systemDefaultZone(),
            configuracao.obter("admin.usuario", "CINEPLUS_ADMIN_USUARIO", null),
            configuracao.obter("admin.senha", "CINEPLUS_ADMIN_SENHA", null)
        );
    }

    public AutenticacaoService autenticacao() { return autenticacao; }
    public SessaoService sessoes() { return sessoes; }
    public EstoqueService estoque() { return estoque; }
    public AssentoService assentos() { return assentos; }
    public CarrinhoService carrinhos() { return carrinhos; }
    public VendaService vendas() { return vendas; }
    public RelatorioService relatorio() { return relatorio; }
    public PrecoService precos() { return precos; }
}
