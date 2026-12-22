package cineplus.service;

import cineplus.exception.NegocioException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class AutenticacaoService {

    private final String usuarioAdmin;
    private final String senhaAdmin;

    public AutenticacaoService(String usuarioAdmin, String senhaAdmin) {
        this.usuarioAdmin = usuarioAdmin;
        this.senhaAdmin = senhaAdmin;
    }
    public boolean autenticar(String usuario, String senha) {
        if (usuarioAdmin == null || senhaAdmin == null) {
            throw new NegocioException(
                "Credenciais do administrador não configuradas (veja cineplus.properties.example).");
        }
        if (usuario == null || senha == null) {
            return false;
        }
        boolean usuarioOk = iguais(usuarioAdmin, usuario.trim());
        boolean senhaOk = iguais(senhaAdmin, senha.trim());
        return usuarioOk && senhaOk;
    }
    private static boolean iguais(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
