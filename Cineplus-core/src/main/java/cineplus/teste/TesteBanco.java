package cineplus.teste;

import cineplus.Contexto;
import cineplus.model.ItemEstoque;
import cineplus.model.ResumoVenda;
import cineplus.model.Sessao;
import java.util.List;

public final class TesteBanco {

    private TesteBanco() {
    }
    public static void executar(Contexto contexto, Verificador v) {
        System.out.println("\n== Teste de leitura no MySQL real ==");
        try {
            List<Sessao> sessoes = contexto.sessoes().listarSessoes();
            v.verificar("Listar sessões (" + sessoes.size() + " encontradas)", true);
            if (!sessoes.isEmpty()) {
                Sessao primeira = sessoes.get(0);
                int ocupados = contexto.assentos().listarOcupados(primeira.id()).size();
                v.verificar("Assentos ocupados da sessão " + primeira.id() + " ("
                    + primeira.filme().titulo() + ", " + primeira.rotuloSala() + "): " + ocupados, true);
            }
            List<ItemEstoque> estoque = contexto.estoque().listar();
            v.verificar("Listar estoque (" + estoque.size() + " produtos)", true);
            estoque.forEach(i -> System.out.printf("           - %s | R$ %s | qtd %d%n",
                i.produto().nome(), i.produto().preco(), i.quantidade()));

            List<ResumoVenda> vendas = contexto.relatorio().listarVendas();
            v.verificar("Relatório de vendas (" + vendas.size() + " vendas)", true);
        } catch (RuntimeException e) {
            v.verificar("Acesso ao banco: " + e.getMessage()
                + (e.getCause() != null ? " -> " + e.getCause().getMessage() : ""), false);
        }
    }
}
