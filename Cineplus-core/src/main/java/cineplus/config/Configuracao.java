package cineplus.config;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Configuracao {

    private final Properties arquivo = new Properties();

    public Configuracao() {
        this(Path.of("cineplus.properties"));
    }

    public Configuracao(Path caminho) {
        if (Files.isRegularFile(caminho)) {
            try (Reader leitor = Files.newBufferedReader(caminho, StandardCharsets.UTF_8)) {
                arquivo.load(leitor);
            } catch (IOException e) {
                throw new UncheckedIOException("não foi possível ler " + caminho, e);
            }
        }
    }
    public String obter(String chave, String variavelAmbiente, String padrao) {
        String doAmbiente = System.getenv(variavelAmbiente);
        if (doAmbiente != null && !doAmbiente.isEmpty()) {
            return doAmbiente;
        }
        String doArquivo = arquivo.getProperty(chave);
        if (doArquivo != null && !doArquivo.isEmpty()) {
            return doArquivo;
        }
        return padrao;
    }
}
