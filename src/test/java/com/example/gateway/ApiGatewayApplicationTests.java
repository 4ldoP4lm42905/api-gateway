package com.example.gateway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica las reglas de seguridad del gateway. Los backends no existen en el test,
 * por lo que una ruta publica devuelve 5xx (no 401) y una protegida sin token devuelve 401.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayApplicationTests {

    @Value("${local.server.port}")
    private int port;

    private WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @Test
    void rutaProtegidaSinTokenDevuelve401() {
        client.get().uri("/api/compras").exchange().expectStatus().isUnauthorized();
        client.get().uri("/api/usuarios").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void tokenInvalidoDevuelve401() {
        client.get().uri("/api/compras").header("Authorization", "Bearer abc.def.ghi")
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void loginEsPublico() {
        client.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"email\":\"a@a.cl\",\"password\":\"x\"}")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotEqualTo(HttpStatus.UNAUTHORIZED.value()));
    }

    @Test
    void healthEsPublico() {
        client.get().uri("/actuator/health").exchange()
                .expectStatus().isOk();
    }
}
