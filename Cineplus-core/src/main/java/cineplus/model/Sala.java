package cineplus.model;

import java.util.Map;

public final class Sala {

    public static final int ASSENTOS_POR_FILA = 10;

    private static final Map<Integer, Integer> CAPACIDADES = Map.of(1, 50, 2, 50, 3, 60, 4, 40);

    private Sala() {
    }

    public static int filas(int numeroSala) {
        return CAPACIDADES.getOrDefault(numeroSala, 0) / ASSENTOS_POR_FILA;
    }

    public static boolean temAssento(int numeroSala, Assento assento) {
        int indiceDaFila = assento.fila().charAt(0) - 'A';
        return indiceDaFila < filas(numeroSala) && assento.numero() <= ASSENTOS_POR_FILA;
    }
}
