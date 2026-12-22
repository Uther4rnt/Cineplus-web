package cineplus.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import cineplus.exception.NegocioException;
import org.junit.Test;

public class AssentoTest {

    @Test
    public void textoMinusculoViraMaiusculo() {
        Assento assento = Assento.parse("a1");

        assertEquals("A", assento.fila());
        assertEquals(1, assento.numero());
        assertEquals("A1", assento.codigo());
    }
    @Test
    public void codigosInvalidosSaoRejeitados() {
        String[] invalidos = {"", "   ", "11", "A", "AA1", "A0", "A1000", "1A", "A-1"};
        for (String codigo : invalidos) {
            assertThrows("'" + codigo + "' deveria ser rejeitado", NegocioException.class,
                () -> Assento.parse(codigo));
        }
    }
}
