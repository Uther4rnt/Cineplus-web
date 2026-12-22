package br.cineplus.cineplus.web.controller;

import cineplus.Contexto;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class LoginController {

    public static final String ADMIN_LOGADO = "adminLogado";
    public record Credenciais(String usuario, String senha) { }
    private final Contexto ctx;
    public LoginController(Contexto ctx) {
        this.ctx = ctx;
    }
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Credenciais c, HttpSession sessao) {
        if (!ctx.autenticacao().autenticar(c.usuario(), c.senha())) {
            return ResponseEntity.status(401).body(Map.of("mensagem", "Usuário ou senha inválidos!"));
        }
        sessao.setAttribute(ADMIN_LOGADO, Boolean.TRUE);
        return ResponseEntity.ok(Map.of("mensagem", "Login realizado."));
    }
    @PostMapping("/logout")
    public Map<String, String> logout(HttpSession sessao) {
        sessao.invalidate();
        return Map.of("mensagem", "Sessão encerrada.");
    }
}
