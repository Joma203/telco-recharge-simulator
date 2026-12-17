package com.telco.recharge;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Base for the HTTP tests: every subclass gets its own SQLite file, created empty, so the schema
 * and the seed data come from the application itself.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractApiIntegrationTest {

    @LocalServerPort
    private int port;

    private RestClient client;

    protected static void useFreshDatabase(DynamicPropertyRegistry registry, String name) {
        Path directory = Path.of("target", "test-data").toAbsolutePath();
        Path database = directory.resolve(name + ".db");
        try {
            Files.createDirectories(directory);
            Files.deleteIfExists(database);
            Files.deleteIfExists(Path.of(database + "-wal"));
            Files.deleteIfExists(Path.of(database + "-shm"));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        registry.add("telco.database.path", database::toString);
    }

    /** Client bound to the randomly assigned port, built lazily once the context is up. */
    protected synchronized RestClient client() {
        if (client == null) {
            client = RestClient.builder()
                    .baseUrl("http://localhost:" + port)
                    .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                    .build();
        }
        return client;
    }

    /** Small helper that keeps test bodies readable when posting JSON. */
    protected <T> T post(String uri, Map<String, ?> body, Class<T> responseType) {
        return client().post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(responseType);
    }

    /** Small helper that keeps test bodies readable when reading JSON. */
    protected <T> T get(String uri, Class<T> responseType) {
        return client().get()
                .uri(uri)
                .retrieve()
                .body(responseType);
    }
}
