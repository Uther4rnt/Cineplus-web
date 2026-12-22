package br.cineplus.cineplus.web.controller;

import cineplus.Contexto;
import cineplus.model.ResumoVenda;
import cineplus.model.Sessao;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    public record NovoFilme(String titulo, String genero, String duracao,
                            String sala, String horario, LocalDate data) { }
    public record NovaQuantidade(int quantidade) { }
    private final Contexto ctx;

    public AdminController(Contexto ctx) {
        this.ctx = ctx;
    }
    @GetMapping("/vendas")                     
    public List<ResumoVenda> vendas() {
        return ctx.relatorio().listarVendas();
    }
    @PostMapping("/filmes")                               
    public Sessao cadastrarFilme(@RequestBody NovoFilme f) {
        return ctx.sessoes().cadastrarFilmeComSessao(
                f.titulo(), f.genero(), f.duracao(), f.sala(), f.horario(), f.data());
    }
    @PutMapping("/sessoes/{id}/cancelar")              
    public Map<String, String> cancelar(@PathVariable int id) {
        ctx.sessoes().cancelarSessao(id);
        return Map.of("mensagem", "Sessão cancelada.");
    }
    @PutMapping("/estoque/{idProduto}")                
    public Map<String, String> estoque(@PathVariable int idProduto, @RequestBody NovaQuantidade n) {
        ctx.estoque().definirQuantidade(idProduto, n.quantidade());
        return Map.of("mensagem", "Estque atualizado.");
    }
}