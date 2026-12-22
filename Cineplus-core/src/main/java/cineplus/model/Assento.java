package cineplus.model;

import cineplus.exception.NegocioException;
public record Assento(String fila, int numero) {

    public Assento {
        if (fila == null || !fila.matches("[A-Z]")) {
            throw new NegocioException("Fila de assento inválida: " + fila);
        }
        if (numero <= 0) {
            throw new NegocioException("Número de assento inválido: " + numero);
        }
    }
    public static Assento parse(String codigo) {
        if (codigo == null) {
            throw new NegocioException("Código de assento inválido.");
        }
        String normalizado = codigo.trim().toUpperCase();
        if (!normalizado.matches("[A-Z]\\d{1,3}")) {
            throw new NegocioException("Código de assento inválido: '" + codigo + "'");
        }
        return new Assento(normalizado.substring(0, 1), Integer.parseInt(normalizado.substring(1)));
    }
    public String codigo() {
        return fila + numero;
    }
    @Override
    public String toString() {
        return codigo();
    }
}
