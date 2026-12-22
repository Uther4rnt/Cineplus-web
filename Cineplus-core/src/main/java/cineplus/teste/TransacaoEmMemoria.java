package cineplus.teste;

import cineplus.repository.TransacaoManager;
import java.util.function.Supplier;

public class TransacaoEmMemoria implements TransacaoManager {

    private int execucoes;
    @Override
    public <T> T executar(Supplier<T> operacao) {
        execucoes++;
        return operacao.get();
    }
    public int execucoes() {
        return execucoes;
    }
}
