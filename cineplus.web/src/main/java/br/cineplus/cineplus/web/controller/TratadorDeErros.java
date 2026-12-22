package br.cineplus.cineplus.web.controller;

import cineplus.exception.NegocioException;
import cineplus.exception.PersistenciaException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class TratadorDeErros {
    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);
    @ExceptionHandler(NegocioException.class)
    public ResponseEntity<Map<String, String>> negocio(NegocioException e) {
        return ResponseEntity.badRequest().body(Map.of("mensagem", e.getMessage()));
    }
    @ExceptionHandler(PersistenciaException.class)
    public ResponseEntity<Map<String, String>> banco(PersistenciaException e) {
        LOG.error("Erro de banco de dados", e); 
        return ResponseEntity.status(500).body(Map.of("mensagem", "Erro ao acessar o banco de dados."));
    }
}