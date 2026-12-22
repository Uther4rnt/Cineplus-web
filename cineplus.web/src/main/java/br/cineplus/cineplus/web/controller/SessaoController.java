package br.cineplus.cineplus.web.controller;
import cineplus.Contexto;
import cineplus.model.Assento;
import cineplus.model.Sessao;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessoes")
public class SessaoController {

    private final Contexto ctx;
    public SessaoController(Contexto ctx) {
        this.ctx = ctx;
    }
    @GetMapping   
    public List<Sessao> listar() {
        return ctx.sessoes().listarSessoes();
    }
    @GetMapping("/{id}/assentos-ocupados")  
    public List<String> ocupados(@PathVariable int id) {
        return ctx.assentos().listarOcupados(id).stream()
                .map(Assento::codigo)
                .sorted()
                .toList();                 
    }
}
