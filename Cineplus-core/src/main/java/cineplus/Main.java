package cineplus;

import cineplus.config.Configuracao;
import cineplus.exception.PersistenciaException;
import cineplus.jdbc.ConexaoJdbc;
import cineplus.jdbc.JdbcAssentoRepository;
import cineplus.jdbc.JdbcEstoqueRepository;
import cineplus.jdbc.JdbcSessaoRepository;
import cineplus.jdbc.JdbcVendaRepository;
import cineplus.model.Assento;
import cineplus.model.Carrinho;
import cineplus.model.Filme;
import cineplus.model.FormaPagamento;
import cineplus.model.ItemVenda;
import cineplus.model.Produto;
import cineplus.model.ResumoPreco;
import cineplus.model.ResumoVenda;
import cineplus.model.Sala;
import cineplus.model.Sessao;
import cineplus.model.Venda;
import cineplus.service.AutenticacaoService;
import cineplus.service.CarrinhoService;
import cineplus.teste.BancoEmMemoria;
import cineplus.teste.ConexaoFalsa;
import cineplus.teste.TesteBanco;
import cineplus.teste.TransacaoEmMemoria;
import cineplus.teste.Verificador;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

public class Main {
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-06-08T18:00:00Z"),
        ZoneId.of("America/Sao_Paulo"));

    private static final Verificador V = new Verificador();

    public static void main(String[] args) {
        System.out.println("=== Testes do cineplus-core (repositórios em memória) ===");

        testarAssento();
        testarPreco();
        testarCarrinho();
        testarAssentosDaSala();
        testarVenda();
        testarRelatorio();
        testarSessoes();
        testarLeituraDeDataHora();
        testarEstoque();
        testarAutenticacao();
        testarTransacaoJdbc();
        testarRegrasDaWeb();

        if (Arrays.asList(args).contains("--banco")) {
            TesteBanco.executar(Contexto.jdbc(new Configuracao()), V);
        }

        System.out.printf("%nResultado: %d OK, %d falha(s)%n", V.ok(), V.falhas());
        System.exit(V.falhas() == 0 ? 0 : 1);
    }
    private static Contexto novoContexto(BancoEmMemoria banco, TransacaoEmMemoria transacao) {
        return new Contexto(transacao, banco, banco, banco, banco, banco, banco, RELOGIO, "admin", "1234");
    }
    private static BancoEmMemoria bancoPadrao() {
        BancoEmMemoria banco = new BancoEmMemoria();
        banco.cadastrarProduto("Pipoca Grande", "20.00", 10);
        banco.cadastrarProduto("Pipoca Média", "15.00", 10);
        banco.cadastrarProduto("Refri Grande", "10.00", 10);
        banco.cadastrarProduto("Refri Médio", "7.00", 10);
        banco.cadastrarSessao("Duna", 2, "19:00");
        return banco;
    }

    private static int idDaSessaoPadrao(BancoEmMemoria banco) {
        return banco.listarAtivas().get(0).id();
    }
    private static void testarAssento() {
        System.out.println("\n== Assento ==");
        V.igual("'a1' e ' A1 ' viram o mesmo assento", Assento.parse("a1"), Assento.parse(" A1 "));
        V.igual("código normalizado em maiúsculas", "B12", Assento.parse("b12").codigo());
        V.esperaNegocio("'1a' é inválido", "inválido", () -> Assento.parse("1a"));
        V.esperaNegocio("null é inválido", "inválido", () -> Assento.parse(null));
    }
    private static void testarPreco() {
        System.out.println("\n== Preço (2 ingressos + 1 pipoca grande = R$ 90,00) ==");
        BancoEmMemoria banco = bancoPadrao();
        Contexto ctx = novoContexto(banco, new TransacaoEmMemoria());

        Carrinho carrinho = ctx.carrinhos().novoCarrinho(idDaSessaoPadrao(banco));
        ctx.carrinhos().selecionarAssento(carrinho, Assento.parse("a1"));
        ctx.carrinhos().selecionarAssento(carrinho, Assento.parse("a2"));
        ctx.carrinhos().adicionarProduto(carrinho, "Pipoca Grande");

        ResumoPreco resumo = ctx.precos().calcular(carrinho);
        V.igual("ingressos (2 x 35,00)", "70.00", resumo.ingressos().toPlainString());
        V.igual("lanches (1 x 20,00)", "20.00", resumo.lanches().toPlainString());
        V.igual("total", "90.00", resumo.total().toPlainString());
    }
    private static void testarCarrinho() {
        System.out.println("\n== Carrinho (estoque e assentos) ==");
        BancoEmMemoria banco = bancoPadrao();
        banco.cadastrarProduto("Bala", "5.00", 2);
        Contexto ctx = novoContexto(banco, new TransacaoEmMemoria());
        int idSessao = idDaSessaoPadrao(banco);
        Carrinho carrinho = ctx.carrinhos().novoCarrinho(idSessao);

        ctx.carrinhos().adicionarProduto(carrinho, "Bala");
        ctx.carrinhos().adicionarProduto(carrinho, "Bala");
        V.esperaNegocio("3ª bala com estoque 2 é bloqueada", "Estoque insuficiente",
            () -> ctx.carrinhos().adicionarProduto(carrinho, "Bala"));
        ctx.carrinhos().removerProduto(carrinho, "Bala");
        V.igual("remover reduz a quantidade para 1", 1,
            carrinho.getItens().get(0).quantidade());
        V.esperaNegocio("produto inexistente", "Produto não encontrado",
            () -> ctx.carrinhos().adicionarProduto(carrinho, "Lagosta"));

        banco.ocupar(idSessao, Assento.parse("A3"));
        V.esperaNegocio("assento ocupado não pode ser escolhido", "ocupado",
            () -> ctx.carrinhos().selecionarAssento(carrinho, Assento.parse("a3")));
        ctx.carrinhos().selecionarAssento(carrinho, Assento.parse("a4"));
        V.igual("assento livre foi adicionado", 1, carrinho.getAssentos().size());
        ctx.carrinhos().liberarAssento(carrinho, Assento.parse("a4"));
        V.igual("assento liberado saiu do carrinho", 0, carrinho.getAssentos().size());
        V.esperaNegocio("sessão inexistente", "não encontrada", () -> ctx.carrinhos().novoCarrinho(999));
    }

    private static void testarAssentosDaSala() {
        System.out.println("\n== Assentos que existem na sala ==");
        V.verificar("sala de 50 lugares: E10 existe", Sala.temAssento(2, Assento.parse("E10")));
        V.verificar("sala de 50 lugares: F1 não existe", !Sala.temAssento(2, Assento.parse("F1")));
        V.verificar("sala de 50 lugares: A11 não existe", !Sala.temAssento(2, Assento.parse("A11")));
        V.verificar("sala de 60 lugares: F10 existe", Sala.temAssento(3, Assento.parse("F10")));
        V.verificar("sala de 40 lugares: D10 existe e E1 não", Sala.temAssento(4, Assento.parse("D10"))
            && !Sala.temAssento(4, Assento.parse("E1")));
        V.verificar("sala que não existe não tem assentos", !Sala.temAssento(9, Assento.parse("A1")));

        BancoEmMemoria banco = bancoPadrao(); 
        Contexto ctx = novoContexto(banco, new TransacaoEmMemoria());
        int idSessao = idDaSessaoPadrao(banco);
        Carrinho carrinho = ctx.carrinhos().novoCarrinho(idSessao);

        V.esperaNegocio("Z99 é recusado ao escolher o assento", "O assento Z99 não existe na Sala 02.",
            () -> ctx.carrinhos().selecionarAssento(carrinho, Assento.parse("Z99")));
        V.esperaNegocio("A11 (número fora da fila) é recusado", "não existe",
            () -> ctx.carrinhos().selecionarAssento(carrinho, Assento.parse("A11")));
        V.esperaNegocio("F1 (fila fora da sala) é recusado", "não existe",
            () -> ctx.carrinhos().selecionarAssento(carrinho, Assento.parse("F1")));
        V.igual("nenhum assento inexistente entrou no carrinho", 0, carrinho.getAssentos().size());

        ctx.carrinhos().selecionarAssento(carrinho, Assento.parse("E10"));
        V.igual("E10 (último lugar da sala) é aceito", 1, carrinho.getAssentos().size());

        Carrinho montadoPorFora = ctx.carrinhos().novoCarrinho(idSessao);
        montadoPorFora.adicionarAssento(Assento.parse("Z99"));
        V.esperaNegocio("finalizar com assento inexistente é recusado", "não existe na Sala 02",
            () -> ctx.vendas().finalizar(montadoPorFora, FormaPagamento.PIX));
        V.igual("a venda recusada não gravou nada", 0, banco.vendas().size());
    }
    private static void testarVenda() {
        System.out.println("\n== Venda ==");
        BancoEmMemoria banco = bancoPadrao();
        TransacaoEmMemoria transacao = new TransacaoEmMemoria();
        Contexto ctx = novoContexto(banco, transacao);
        int idSessao = idDaSessaoPadrao(banco);
        Carrinho carrinho = ctx.carrinhos().novoCarrinho(idSessao);
        ctx.carrinhos().selecionarAssento(carrinho, Assento.parse("a1"));
        ctx.carrinhos().selecionarAssento(carrinho, Assento.parse("a2"));
        ctx.carrinhos().adicionarProduto(carrinho, "Pipoca Grande");
        ctx.carrinhos().adicionarProduto(carrinho, "Refri Médio");
        ctx.carrinhos().adicionarProduto(carrinho, "Refri Médio");

        Venda venda = ctx.vendas().finalizar(carrinho, FormaPagamento.PIX);
        V.verificar("venda recebeu id", venda.getId() != null);
        V.igual("total = 70 + 20 + 14", "104.00", venda.getValorTotal().toPlainString());
        V.igual("status gravado como no desktop", "Finalizado (Pix)", venda.getStatusPagamento());
        V.igual("estoque da pipoca grande baixou", 9, banco.quantidadeEmEstoque("Pipoca Grande"));
        V.igual("estoque do refri médio baixou", 8, banco.quantidadeEmEstoque("Refri Médio"));
        V.verificar("assentos vendidos agora aparecem como ocupados",
            ctx.assentos().listarOcupados(idSessao).containsAll(
                java.util.List.of(Assento.parse("A1"), Assento.parse("A2"))));
        V.igual("tudo ocorreu em 1 transação", 1, transacao.execucoes());
        Carrinho vazio = ctx.carrinhos().novoCarrinho(idSessao);
        V.esperaNegocio("carrinho vazio", "vazio", () -> ctx.vendas().finalizar(vazio, FormaPagamento.PIX));
        Carrinho semPagamento = ctx.carrinhos().novoCarrinhoSomenteLanches();
        ctx.carrinhos().adicionarProduto(semPagamento, "Pipoca Média");
        V.esperaNegocio("sem forma de pagamento", "forma de pagamento",
            () -> ctx.vendas().finalizar(semPagamento, null));


        BancoEmMemoria bancoFalha = bancoPadrao();
        Contexto ctxFalha = novoContexto(bancoFalha, new TransacaoEmMemoria());
        Carrinho c = ctxFalha.carrinhos().novoCarrinhoSomenteLanches();
        ctxFalha.carrinhos().adicionarProduto(c, "Pipoca Grande");
        bancoFalha.falharAoSalvarVenda = true;
        boolean lancou = false;
        try {
            ctxFalha.vendas().finalizar(c, FormaPagamento.DINHEIRO);
        } catch (PersistenciaException e) {
            lancou = true;
        }
        V.verificar("falha de banco propaga PersistenciaException", lancou);
        V.igual("estoque intacto após falha", 10, bancoFalha.quantidadeEmEstoque("Pipoca Grande"));
        V.igual("nenhuma venda gravada após falha", 0, bancoFalha.vendas().size());


        BancoEmMemoria bancoEstoque = bancoPadrao();
        Contexto ctxEstoque = novoContexto(bancoEstoque, new TransacaoEmMemoria());
        Carrinho c2 = ctxEstoque.carrinhos().novoCarrinhoSomenteLanches();
        ctxEstoque.carrinhos().adicionarProduto(c2, "Pipoca Grande");
        ctxEstoque.carrinhos().adicionarProduto(c2, "Pipoca Grande");
        bancoEstoque.definirQuantidade(bancoEstoque.buscarPorNome("Pipoca Grande").get().id(), 1);
        V.esperaNegocio("estoque reconferido ao finalizar", "Estoque insuficiente",
            () -> ctxEstoque.vendas().finalizar(c2, FormaPagamento.CREDITO));
        V.igual("nenhuma venda gravada (estoque)", 0, bancoEstoque.vendas().size());


        BancoEmMemoria bancoAssento = bancoPadrao();
        Contexto ctxAssento = novoContexto(bancoAssento, new TransacaoEmMemoria());
        int idS = idDaSessaoPadrao(bancoAssento);
        Carrinho c3 = ctxAssento.carrinhos().novoCarrinho(idS);
        ctxAssento.carrinhos().selecionarAssento(c3, Assento.parse("b5"));
        bancoAssento.ocupar(idS, Assento.parse("B5"));
        V.esperaNegocio("assento reconferido ao finalizar", "ocupado",
            () -> ctxAssento.vendas().finalizar(c3, FormaPagamento.DEBITO));
    }
    private static void testarRelatorio() {
        System.out.println("\n== Relatório de vendas ==");
        BancoEmMemoria banco = bancoPadrao();
        Contexto ctx = novoContexto(banco, new TransacaoEmMemoria());

        Carrinho comIngresso = ctx.carrinhos().novoCarrinho(idDaSessaoPadrao(banco));
        ctx.carrinhos().selecionarAssento(comIngresso, Assento.parse("a2"));
        ctx.carrinhos().selecionarAssento(comIngresso, Assento.parse("a1"));
        ctx.vendas().finalizar(comIngresso, FormaPagamento.CREDITO);

        Carrinho soLanche = ctx.carrinhos().novoCarrinhoSomenteLanches();
        ctx.carrinhos().adicionarProduto(soLanche, "Refri Grande");
        ctx.vendas().finalizar(soLanche, FormaPagamento.DINHEIRO);

        java.util.List<ResumoVenda> linhas = ctx.relatorio().listarVendas();
        V.igual("2 vendas listadas", 2, linhas.size());
        V.igual("mais recente primeiro: só lanches", "Apenas Lanches", linhas.get(0).descricaoSessao());
        V.igual("assentos sem sessão", "-", linhas.get(0).assentosTexto());
        V.igual("descrição da sessão", "Duna (19:00) - Sala 02", linhas.get(1).descricaoSessao());
        V.igual("assentos como no desktop", "A2, A1", linhas.get(1).assentosTexto());
    }

    private static void testarSessoes() {
        System.out.println("\n== Sessões (cadastro e cancelamento) ==");
        BancoEmMemoria banco = new BancoEmMemoria();
        TransacaoEmMemoria transacao = new TransacaoEmMemoria();
        Contexto ctx = novoContexto(banco, transacao);

        Sessao futura = ctx.sessoes().cadastrarFilmeComSessao("Duna", "Ficção", "155 min", "Sala 02", "19:00");
        V.verificar("sessão cadastrada recebeu id", futura.id() != null);
        V.igual("sala lida do texto 'Sala 02'", 2, futura.sala());
        V.igual("horário", "19:00", futura.horario().toString());
        V.igual("status inicial", Sessao.STATUS_DISPONIVEL, futura.status());
        V.igual("filme e sessão em 1 transação", 1, transacao.execucoes());
        V.igual("rótulo da sala 10 (antes saía 'Sala 010')", "Sala 10",
            new Sessao(1, futura.filme(), 10, futura.dataHora(), Sessao.STATUS_DISPONIVEL).rotuloSala());

        V.esperaNegocio("título vazio", "título", () ->
            ctx.sessoes().cadastrarFilmeComSessao("  ", "Ficção", "100", "Sala 01", "14:00"));
        V.esperaNegocio("horário inválido", "Horário inválido", () ->
            ctx.sessoes().cadastrarFilmeComSessao("X", "Y", "100", "Sala 01", "25:99"));
        V.esperaNegocio("sala inválida", "Sala inválida", () ->
            ctx.sessoes().cadastrarFilmeComSessao("X", "Y", "100", "Sala", "14:00"));

        Sessao iniciada = ctx.sessoes().cadastrarFilmeComSessao("Matrix", "Ação", "136 min", "Sala 01", "14:00");
        V.esperaNegocio("não cancela sessão já iniciada (14:00 < 15:00)", "já iniciadas",
            () -> ctx.sessoes().cancelarSessao(iniciada.id()));

        ctx.sessoes().cancelarSessao(futura.id());
        V.igual("sessão futura foi cancelada", Sessao.STATUS_CANCELADA,
            banco.buscarPorId(futura.id()).get().status());
        V.igual("sessão cancelada some da listagem", 1, ctx.sessoes().listarSessoes().size());
        V.esperaNegocio("cancelar de novo", "já foi cancelada", () -> ctx.sessoes().cancelarSessao(futura.id()));
        V.esperaNegocio("cancelar inexistente", "não encontrada", () -> ctx.sessoes().cancelarSessao(999));

        Sessao deAmanha = ctx.sessoes().cadastrarFilmeComSessao("Barbie", "Comédia", "114 min",
            "Sala 03", "14:00", LocalDate.of(2026, 6, 9));
        ctx.sessoes().cancelarSessao(deAmanha.id());
        V.igual("sessão de amanhã às 14:00 pode ser cancelada (hoje já passou das 14:00)",
            Sessao.STATUS_CANCELADA, banco.buscarPorId(deAmanha.id()).get().status());
        Sessao deOntem = ctx.sessoes().cadastrarFilmeComSessao("Oppenheimer", "Drama", "180 min",
            "Sala 04", "19:00", LocalDate.of(2026, 6, 7));
        V.esperaNegocio("sessão de ontem às 19:00 não pode ser cancelada", "já iniciadas",
            () -> ctx.sessoes().cancelarSessao(deOntem.id()));
        V.esperaNegocio("data da sessão é obrigatória", "data da sessão", () ->
            ctx.sessoes().cadastrarFilmeComSessao("X", "Y", "100", "Sala 01", "14:00", null));
    }

    private static void testarLeituraDeDataHora() {
        System.out.println("\n== Coluna data_hora (DATETIME e linhas antigas do desktop) ==");
        try {
            V.igual("DATETIME do MySQL", LocalDateTime.of(2026, 6, 8, 14, 0),
                JdbcSessaoRepository.lerDataHora("2026-06-08 14:00:00"));
            V.igual("DATETIME com fração", LocalDateTime.of(2026, 6, 8, 14, 0),
                JdbcSessaoRepository.lerDataHora("2026-06-08 14:00:00.0"));
            V.igual("texto antigo '14:00' (data legada 01/01/1970)", LocalDateTime.of(1970, 1, 1, 14, 0),
                JdbcSessaoRepository.lerDataHora("14:00"));
            V.igual("data zerada '0000-00-00 16:00:00'", LocalDateTime.of(1970, 1, 1, 16, 0),
                JdbcSessaoRepository.lerDataHora("0000-00-00 16:00:00"));
        } catch (SQLException e) {
            V.verificar("leitura de data/hora válida não deveria falhar: " + e.getMessage(), false);
        }
        for (String invalido : new String[]{"abc", "", "25:99"}) {
            boolean recusou = false;
            try {
                JdbcSessaoRepository.lerDataHora(invalido);
            } catch (SQLException e) {
                recusou = true;
            }
            V.verificar("valor inválido '" + invalido + "' é recusado", recusou);
        }

        ConexaoFalsa bd = new ConexaoFalsa();
        JdbcSessaoRepository repositorio = new JdbcSessaoRepository(new ConexaoJdbc(bd.fabrica()));
        repositorio.salvar(new Sessao(null, new Filme(3, "Duna", "Ficção", "155"), 2,
            LocalDateTime.of(2026, 6, 8, 19, 0), Sessao.STATUS_DISPONIVEL));
        V.verificar("grava data e hora completas na coluna DATETIME (e não só '19:00')",
            bd.eventos().contains("param 3=2026-06-08 19:00:00.0"));
    }

    private static void testarEstoque() {
        System.out.println("\n== Estoque ==");
        BancoEmMemoria banco = bancoPadrao();
        Contexto ctx = novoContexto(banco, new TransacaoEmMemoria());
        int idPipoca = banco.buscarPorNome("Pipoca Grande").get().id();

        V.igual("4 produtos listados", 4, ctx.estoque().listar().size());
        V.esperaNegocio("quantidade negativa", "negativa", () -> ctx.estoque().definirQuantidade(idPipoca, -1));
        ctx.estoque().definirQuantidade(idPipoca, 7);
        V.igual("quantidade atualizada", 7, banco.quantidadeEmEstoque("Pipoca Grande"));
        V.esperaNegocio("produto sem estoque cadastrado", "sem registro", () -> ctx.estoque().definirQuantidade(999, 1));
    }

    private static void testarTransacaoJdbc() {
        System.out.println("\n== Transação JDBC (conexão simulada) ==");

        ConexaoFalsa ok = new ConexaoFalsa();
        ConexaoJdbc conexaoOk = new ConexaoJdbc(ok.fabrica());
        JdbcEstoqueRepository estoqueOk = new JdbcEstoqueRepository(conexaoOk);
        conexaoOk.executarSemRetorno(() -> {
            estoqueOk.baixar(1, 2);
            estoqueOk.baixar(2, 1);
        });
        V.igual("2 operações compartilharam 1 conexão", 1, ok.conexoesAbertas());
        V.igual("1 commit", 1, ok.contar("commit"));
        V.igual("nenhum rollback", 0, ok.contar("rollback"));
        V.igual("conexão fechada ao final", 1, ok.contar("close"));
        V.verificar("baixa envia (quantidade, produto, quantidade) = (2, 1, 2)",
            ok.eventos().containsAll(List.of("param 1=2", "param 2=1", "param 3=2")));

        ConexaoFalsa falha = new ConexaoFalsa();
        ConexaoJdbc conexaoFalha = new ConexaoJdbc(falha.fabrica());
        JdbcEstoqueRepository estoqueFalha = new JdbcEstoqueRepository(conexaoFalha);
        V.esperaNegocio("2ª baixa sem estoque lança NegocioException", "Estoque insuficiente",
            () -> conexaoFalha.executarSemRetorno(() -> {
                estoqueFalha.baixar(1, 2);
                falha.setLinhasAfetadas(0); 
                estoqueFalha.baixar(2, 99);
            }));
        V.igual("rollback executado", 1, falha.contar("rollback"));
        V.igual("nenhum commit", 0, falha.contar("commit"));
        V.igual("conexão fechada mesmo com falha", 1, falha.contar("close"));

        ConexaoFalsa solta = new ConexaoFalsa();
        JdbcEstoqueRepository estoqueSolto = new JdbcEstoqueRepository(new ConexaoJdbc(solta.fabrica()));
        estoqueSolto.baixar(1, 1);
        estoqueSolto.baixar(1, 1);
        V.igual("2 operações soltas = 2 conexões", 2, solta.conexoesAbertas());
        V.igual("sem transação não há commit", 0, solta.contar("commit"));

        ConexaoFalsa aninhada = new ConexaoFalsa();
        ConexaoJdbc conexaoAninhada = new ConexaoJdbc(aninhada.fabrica());
        conexaoAninhada.executar(() -> conexaoAninhada.executar(() -> "interna"));
        V.igual("aninhada reaproveita a transação externa", 1, aninhada.contar("setAutoCommit(false)"));
        V.igual("um único commit", 1, aninhada.contar("commit"));

        ConexaoFalsa quebrada = new ConexaoFalsa();
        quebrada.setFalharAoPreparar(true);
        boolean convertida = false;
        try {
            new JdbcEstoqueRepository(new ConexaoJdbc(quebrada.fabrica())).listar();
        } catch (PersistenciaException e) {
            convertida = e.getCause() instanceof java.sql.SQLException;
        }
        V.verificar("SQLException é convertida em PersistenciaException", convertida);

        ConexaoFalsa vendaBd = new ConexaoFalsa();
        ConexaoJdbc conexaoVenda = new ConexaoJdbc(vendaBd.fabrica());
        JdbcAssentoRepository assentosJdbc = new JdbcAssentoRepository(conexaoVenda);
        JdbcVendaRepository vendasJdbc = new JdbcVendaRepository(conexaoVenda, assentosJdbc);
        Sessao sessao = new Sessao(7, new Filme(3, "Duna", "Ficção", "155"), 2,
            LocalDateTime.of(2026, 6, 8, 19, 0), Sessao.STATUS_DISPONIVEL);
        Produto pipoca = new Produto(1, "Pipoca Grande", new BigDecimal("20.00"));
        Venda venda = new Venda(LocalDateTime.now(RELOGIO), sessao,
            List.of(Assento.parse("A1"), Assento.parse("A2")), List.of(new ItemVenda(pipoca, 1)),
            FormaPagamento.PIX, new BigDecimal("90.00"));
        vendasJdbc.salvar(venda);
        V.igual("venda inteira em 1 conexão", 1, vendaBd.conexoesAbertas());
        V.igual("venda inteira em 1 commit", 1, vendaBd.contar("commit"));
        V.igual("ordem dos INSERTs",
            List.of("Venda", "Assento", "Ingresso", "Assento", "Ingresso", "Item_venda"),
            vendaBd.tabelasInseridas());
        V.igual("id gerado foi gravado na venda", ConexaoFalsa.CHAVE_GERADA, venda.getId());
    }

    private static void testarRegrasDaWeb() {
        System.out.println("\n== Regras da versão web (limites, conflitos, edição) ==");

        BancoEmMemoria banco = bancoPadrao();
        Contexto ctx = novoContexto(banco, new TransacaoEmMemoria());
        Carrinho cheio = ctx.carrinhos().novoCarrinho(idDaSessaoPadrao(banco));
        for (int i = 1; i <= CarrinhoService.MAX_ASSENTOS; i++) {
            ctx.carrinhos().selecionarAssento(cheio, Assento.parse("A" + i));
        }
        V.igual("10 assentos cabem no carrinho", 10, cheio.getAssentos().size());
        V.esperaNegocio("o 11º assento é recusado", "Máximo de 10", () ->
            ctx.carrinhos().selecionarAssento(cheio, Assento.parse("B1")));
        ctx.carrinhos().selecionarAssento(cheio, Assento.parse("A1"));
        V.igual("repetir um assento já escolhido não muda o carrinho", 10, cheio.getAssentos().size());

        Sessao iniciada = banco.cadastrarSessao("Matrix", 1, "14:00");
        V.esperaNegocio("não abre carrinho para sessão já iniciada", "já começou", () ->
            ctx.carrinhos().novoCarrinho(iniciada.id()));

        Clock manha = Clock.fixed(Instant.parse("2026-06-08T13:00:00Z"), ZoneId.of("America/Sao_Paulo")); // 10:00
        Contexto ctxManha = new Contexto(new TransacaoEmMemoria(), banco, banco, banco, banco, banco, banco,
            manha, "admin", "1234");
        Carrinho daManha = ctxManha.carrinhos().novoCarrinho(iniciada.id());
        ctxManha.carrinhos().selecionarAssento(daManha, Assento.parse("C3"));
        V.esperaNegocio("carrinho aberto às 10:00 não finaliza às 15:00 (sessão das 14:00)", "já começou", () ->
            ctx.vendas().finalizar(daManha, FormaPagamento.PIX));
        V.verificar("nenhuma venda foi gravada", banco.vendas().isEmpty());

        BancoEmMemoria b2 = new BancoEmMemoria();
        Contexto c2 = novoContexto(b2, new TransacaoEmMemoria());
        Sessao duna = c2.sessoes().cadastrarFilmeComSessao("Duna", "Ficção", "166 min", "Sala 02", "19:00");
        V.esperaNegocio("mesma sala, data e horário é recusado", "Já existe uma sessão na Sala 02", () ->
            c2.sessoes().cadastrarFilmeComSessao("Wicked", "Musical", "160 min", "Sala 02", "19:00"));
        V.igual("a tentativa recusada não deixou filme sem sessão", 1, b2.filmes().size());
        c2.sessoes().cadastrarFilmeComSessao("Wicked", "Musical", "160 min", "Sala 03", "19:00");
        c2.sessoes().cadastrarFilmeComSessao("Moana 2", "Aventura", "100 min", "Sala 02", "21:00");
        c2.sessoes().cadastrarFilmeComSessao("Gladiador II", "Ação", "148 min", "Sala 02", "19:00",
            LocalDate.of(2026, 6, 9));
        V.igual("outra sala, outro horário e outro dia são aceitos", 4, c2.sessoes().listarSessoes().size());
        c2.sessoes().cancelarSessao(duna.id());
        c2.sessoes().cadastrarFilmeComSessao("Divertida Mente 2", "Animação", "96 min", "Sala 02", "19:00");
        V.igual("sessão cancelada libera a sala e o horário", 4, c2.sessoes().listarSessoes().size());


        Filme moana = c2.sessoes().listarFilmes().stream()
            .filter(f -> f.titulo().equals("Moana 2")).findFirst().orElseThrow();
        Sessao extra = c2.sessoes().agendarSessao(moana.id(), "Sala 01", "16:00", LocalDate.of(2026, 6, 10));
        V.igual("sessão agendada para o filme existente", moana.id(), extra.filme().id());
        V.igual("agendar não cria outro filme", 5, c2.sessoes().listarFilmes().size());
        V.esperaNegocio("agendar filme inexistente", "Filme não encontrado", () ->
            c2.sessoes().agendarSessao(999, "Sala 01", "16:00", LocalDate.of(2026, 6, 10)));
        V.esperaNegocio("agendar em sala e horário ocupados", "Já existe uma sessão", () ->
            c2.sessoes().agendarSessao(moana.id(), "Sala 01", "16:00", LocalDate.of(2026, 6, 10)));
        V.esperaNegocio("agendar sem data", "data da sessão", () ->
            c2.sessoes().agendarSessao(moana.id(), "Sala 01", "17:00", null));

        Filme editado = c2.sessoes().editarFilme(moana.id(), "  Moana 2 (dublado) ", "Animação", "100 min");
        V.igual("título editado, sem espaços nas pontas", "Moana 2 (dublado)", editado.titulo());
        V.igual("a sessão passa a mostrar o título novo", "Moana 2 (dublado)",
            b2.buscarPorId(extra.id()).orElseThrow().filme().titulo());
        V.esperaNegocio("editar filme sem título", "título", () ->
            c2.sessoes().editarFilme(moana.id(), " ", "Animação", "100 min"));
        V.esperaNegocio("editar filme inexistente", "Filme não encontrado", () ->
            c2.sessoes().editarFilme(999, "X", "Y", "1"));

        Sessao alterada = c2.sessoes().editarSessao(extra.id(), "Sala 04", "18:00", LocalDate.of(2026, 6, 11));
        V.igual("sessão editada: sala", 4, alterada.sala());
        V.igual("sessão editada: data e hora", LocalDateTime.of(2026, 6, 11, 18, 0),
            b2.buscarPorId(extra.id()).orElseThrow().dataHora());
        V.esperaNegocio("editar para sala e horário ocupados", "Já existe uma sessão", () ->
            c2.sessoes().editarSessao(extra.id(), "Sala 03", "19:00", LocalDate.of(2026, 6, 8)));
        Sessao igual = c2.sessoes().editarSessao(extra.id(), "Sala 04", "18:00", LocalDate.of(2026, 6, 11));
        V.verificar("salvar sem mudar nada não conflita com a própria sessão", igual.id().equals(extra.id()));

        Sessao passada = b2.cadastrarSessao("Antigo", 1, "14:00");
        V.esperaNegocio("não edita sessão já iniciada", "já iniciadas", () ->
            c2.sessoes().editarSessao(passada.id(), "Sala 01", "20:00", LocalDate.of(2026, 6, 8)));

        Sessao vendida = c2.sessoes().agendarSessao(moana.id(), "Sala 01", "13:00", LocalDate.of(2026, 6, 12));
        b2.ocupar(vendida.id(), Assento.parse("A1"));
        V.esperaNegocio("com ingresso vendido não troca de sala", "não é possível trocar a sala", () ->
            c2.sessoes().editarSessao(vendida.id(), "Sala 02", "13:00", LocalDate.of(2026, 6, 12)));
        V.igual("com ingresso vendido ainda pode mudar o horário", "14:30",
            c2.sessoes().editarSessao(vendida.id(), "Sala 01", "14:30", LocalDate.of(2026, 6, 12)).horario().toString());
        c2.sessoes().cancelarSessao(vendida.id());
        V.esperaNegocio("não edita sessão cancelada", "cancelada", () ->
            c2.sessoes().editarSessao(vendida.id(), "Sala 01", "15:00", LocalDate.of(2026, 6, 12)));

        ConexaoFalsa duplicado = new ConexaoFalsa();
        duplicado.setViolarUnicidadeDoIngresso(true);
        ConexaoJdbc conexaoDuplicado = new ConexaoJdbc(duplicado.fabrica());
        JdbcVendaRepository vendasDuplicadas = new JdbcVendaRepository(conexaoDuplicado,
            new JdbcAssentoRepository(conexaoDuplicado));
        Sessao sessaoDoBanco = new Sessao(7, new Filme(3, "Duna", "Ficção", "155"), 2,
            LocalDateTime.of(2026, 6, 8, 19, 0), Sessao.STATUS_DISPONIVEL);
        Venda vendaRepetida = new Venda(LocalDateTime.now(RELOGIO), sessaoDoBanco, List.of(Assento.parse("A1")),
            List.of(), FormaPagamento.PIX, new BigDecimal("35.00"));
        V.esperaNegocio("assento repetido no banco vira 'já está ocupado'", "O assento A1 já está ocupado!", () ->
            vendasDuplicadas.salvar(vendaRepetida));
        V.igual("a transação foi desfeita (rollback)", 1, duplicado.contar("rollback"));
        V.igual("e nada foi confirmado (commit)", 0, duplicado.contar("commit"));
    }

    private static void testarAutenticacao() {
        System.out.println("\n== Autenticação ==");
        Contexto ctx = novoContexto(new BancoEmMemoria(), new TransacaoEmMemoria());
        V.verificar("admin/1234 entra", ctx.autenticacao().autenticar("admin", "1234"));
        V.verificar("espaços ao redor são ignorados (como no desktop)", ctx.autenticacao().autenticar(" admin ", " 1234 "));
        V.verificar("senha errada", !ctx.autenticacao().autenticar("admin", "0000"));
        V.verificar("usuário errado", !ctx.autenticacao().autenticar("root", "1234"));
        V.verificar("campos nulos", !ctx.autenticacao().autenticar(null, null));
        V.esperaNegocio("sem credenciais configuradas", "não configuradas",
            () -> new AutenticacaoService(null, null).autenticar("admin", "1234"));
    }
}
