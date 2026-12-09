package com.example.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tabla de enrutamiento del API Gateway.
 * Los microservicios NO publican puertos hacia Internet: solo el gateway (8080) es accesible,
 * y resuelve los destinos con Eureka ("lb://ms-usuarios") balanceando entre las replicas.
 */
@Configuration
public class RoutesConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder,
                               @Value("${gateway.usuarios-uri}") String usuariosUri,
                               @Value("${gateway.compras-uri}") String comprasUri) {
        return builder.routes()
                .route("auth", r -> r.path("/api/auth/**")
                        .uri(usuariosUri))
                .route("usuarios", r -> r.path("/api/usuarios/**")
                        .filters(f -> f.retry(2))          // reintenta GET si una replica falla
                        .uri(usuariosUri))
                .route("compras", r -> r.path("/api/compras/**")
                        .filters(f -> f.retry(2))
                        .uri(comprasUri))
                .route("videojuegos", r -> r.path("/api/videojuegos/**")
                        .filters(f -> f.retry(2))
                        .uri(comprasUri))                  // el catalogo vive en ms-compras (misma BD)
                .build();
    }
}
