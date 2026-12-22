package cineplus.model;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Sessão de um filme em uma sala, em uma data e hora (coluna DATETIME do banco).
 * O texto de exibição da sala ("Sala 02") fica aqui, e não mais no DAO ("Sala 0" + id,
 * que gerava "Sala 010" a partir da sala 10).
 */
public record Sessao(Integer id, Filme filme, int sala, LocalDateTime dataHora, String status) {

    public static final String STATUS_DISPONIVEL = "Disponível";
    public static final String STATUS_CANCELADA = "Cancelada";

    public String rotuloSala() {
        return String.format("Sala %02d", sala);
    }

    /** Hora da sessão (ex.: 14:00), que é o que as telas exibem. */
    public LocalTime horario() {
        return dataHora.toLocalTime();
    }

    /** A sessão é considerada iniciada quando a data e a hora dela já chegaram. */
    public boolean jaIniciada(LocalDateTime agora) {
        return !dataHora.isAfter(agora);
    }

    public boolean estaCancelada() {
        return STATUS_CANCELADA.equalsIgnoreCase(status);
    }
}
