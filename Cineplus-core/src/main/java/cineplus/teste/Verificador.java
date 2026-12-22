package cineplus.teste;

import cineplus.exception.NegocioException;

public class Verificador {

    private int ok;
    private int falhas;

    public void verificar(String descricao, boolean condicao) {
        if (condicao) {
            ok++;
            System.out.println("  [OK]     " + descricao);
        } else {
            falhas++;
            System.out.println("  [FALHOU] " + descricao);
        }
    }
    public void igual(String descricao, Object esperado, Object obtido) {
        boolean iguais = esperado == null ? obtido == null : esperado.equals(obtido);
        if (iguais) {
            verificar(descricao, true);
        } else {
            verificar(descricao + "  (esperado: " + esperado + " | obtido: " + obtido + ")", false);
        }
    }
    public void esperaNegocio(String descricao, String trechoDaMensagem, Runnable operacao) {
        try {
            operacao.run();
            verificar(descricao + "  (nenhuma exceção foi lançada)", false);
        } catch (NegocioException e) {
            boolean mensagemOk = trechoDaMensagem == null || e.getMessage().contains(trechoDaMensagem);
            verificar(descricao + (mensagemOk ? "" : "  (mensagem: " + e.getMessage() + ")"), mensagemOk);
        } catch (RuntimeException e) {
            verificar(descricao + "  (exceção inesperada: " + e + ")", false);
        }
    }
    public int ok() {
        return ok;
    }
    public int falhas() {
        return falhas;
    }
}
