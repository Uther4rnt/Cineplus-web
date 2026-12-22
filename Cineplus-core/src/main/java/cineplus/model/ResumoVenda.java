package cineplus.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
public record ResumoVenda(LocalDateTime dataHora, String tituloFilme, LocalTime horario, Integer sala,
                          List<Assento> assentos, BigDecimal valorTotal, String statusPagamento) {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    public String descricaoSessao() {
        if (tituloFilme == null) {
            return "Apenas Lanches";
        }
        return String.format("%s (%s) - Sala %02d", tituloFilme, horario.format(HORA), sala);
    }
    public String assentosTexto() {
        if (assentos.isEmpty()) {
            return "-";
        }
        return assentos.stream().map(Assento::codigo).collect(Collectors.joining(", "));
    }
}
