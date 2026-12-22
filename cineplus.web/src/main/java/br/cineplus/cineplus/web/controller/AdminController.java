package br.cineplus.cineplus.web.controller;

import cineplus.Contexto;
import cineplus.model.Filme;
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
    public record NovaSessao(int filmeId, String sala, String horario, LocalDate data) { }

    public record DadosFilme(String titulo, String genero, String duracao) { }

    public record DadosSessao(String sala, String horario, LocalDate data) { }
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
    @GetMapping("/filmes")                                 
    public List<Filme> filmes() {
        return ctx.sessoes().listarFilmes();
    }
    @PostMapping("/sessoes")                           
    public Sessao agendar(@RequestBody NovaSessao s) {
        return ctx.sessoes().agendarSessao(s.filmeId(), s.sala(), s.horario(), s.data());
    }
    @PutMapping("/filmes/{id}")                      
    public Filme editarFilme(@PathVariable int id, @RequestBody DadosFilme f) {
        return ctx.sessoes().editarFilme(id, f.titulo(), f.genero(), f.duracao());
    }
    @PutMapping("/sessoes/{id}")                       
    public Sessao editarSessao(@PathVariable int id, @RequestBody DadosSessao s) {
        return ctx.sessoes().editarSessao(id, s.sala(), s.horario(), s.data());
    }
}