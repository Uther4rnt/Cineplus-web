package cineplus.repository;

import java.util.function.Supplier;

public interface TransacaoManager {
    <T> T executar(Supplier<T> operacao);
    default void executarSemRetorno(Runnable operacao) {
        executar(() -> {
            operacao.run();
            return null;
        });
    }
}
