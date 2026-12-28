package cineplus.model;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SalaTest {

    @Test
    public void ultimoAssentoDeCadaSalaExiste() {
        assertTrue(Sala.temAssento(2, Assento.parse("A1")));
        assertTrue(Sala.temAssento(2, Assento.parse("E10")));
        assertTrue(Sala.temAssento(3, Assento.parse("F10")));
        assertTrue(Sala.temAssento(4, Assento.parse("D10")));
    }

    @Test
    public void assentosForaDaSalaNaoExistem() {
        assertFalse(Sala.temAssento(2, Assento.parse("F1")));
        assertFalse(Sala.temAssento(2, Assento.parse("A11")));
        assertFalse(Sala.temAssento(2, Assento.parse("Z99")));
        assertFalse(Sala.temAssento(4, Assento.parse("E1")));
        assertFalse(Sala.temAssento(9, Assento.parse("A1")));
    }
}
