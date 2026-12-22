package br.cineplus.cineplus.web.controller;

import cineplus.Contexto;
import cineplus.model.ItemEstoque;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/produtos")
public class ProdutoController {
    private final Contexto ctx;
    public ProdutoController(Contexto ctx) {
        this.ctx = ctx;
    }
    @GetMapping                          
    public List<ItemEstoque> listar() {
        return ctx.estoque().listar();
    }
}
