package cineplus.model;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import org.junit.Test;

public class SessaoTest {

    private final Filme filme = new Filme(1, "Duna", "Ficção", "155");

    private Sessao sessaoEm(int dia, int hora, int minuto) {
        return new Sessao(1, filme, 2, LocalDateTime.of(2026, 6, dia, hora, minuto), Sessao.STATUS_DISPONIVEL);
    }
    @Test
    public void umMinutoAntesDoInicioAindaNaoComecou() {
        assertFalse(sessaoEm(8, 15, 0).jaIniciada(LocalDateTime.of(2026, 6, 8, 14, 59)));
    }
    @Test
    public void noInstanteDoInicioJaComecou() {
        assertTrue(sessaoEm(8, 15, 0).jaIniciada(LocalDateTime.of(2026, 6, 8, 15, 0)));
    }
    @Test
    public void sessaoDeOntemJaComecouMesmoComHoraDoDiaMenor() {
        assertTrue(sessaoEm(7, 19, 0).jaIniciada(LocalDateTime.of(2026, 6, 8, 15, 0)));
    }
}
