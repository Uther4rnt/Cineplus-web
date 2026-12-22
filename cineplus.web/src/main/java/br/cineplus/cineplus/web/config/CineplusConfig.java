package br.cineplus.cineplus.web.config;

import cineplus.Contexto;
import cineplus.config.Configuracao;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CineplusConfig {

    @Bean
    public Contexto contexto() {
        return Contexto.jdbc(new Configuracao());
    }
}
