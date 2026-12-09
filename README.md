# api-gateway

**Punto de entrada único** del sistema (Spring Cloud Gateway, WebFlux).
Es el único servicio que publica un puerto hacia Internet; los microservicios solo son
alcanzables dentro de la red overlay de Docker Swarm.

| | |
|---|---|
| Puerto | `8080` |
| Descubrimiento | Eureka (`lb://ms-usuarios`, `lb://ms-compras`) |
| Imagen | `<DOCKERHUB_USERNAME>/api-gateway` |

## Rutas

| Ruta | Destino | Acceso |
|---|---|---|
| `POST /api/auth/login`, `POST /api/auth/register` | `lb://ms-usuarios` | público |
| `/api/auth/**` (resto) | `lb://ms-usuarios` | JWT |
| `/api/usuarios/**` | `lb://ms-usuarios` | JWT (DELETE: rol ADMIN) |
| `/api/compras/**` | `lb://ms-compras` | JWT |
| `/api/videojuegos/**` | `lb://ms-compras` | JWT (escritura: rol ADMIN, validado en ms-compras) |
| `/actuator/health` | gateway | público |

## Cómo protege el backend

1. **Validación del JWT en el borde** (firma HS256 + expiración): un token ausente, alterado o vencido
   se rechaza con `401` sin llegar a los microservicios.
2. **Autorización por rol** (`DELETE /api/usuarios/**` solo ADMIN).
3. **Aislamiento de red**: en el stack de Swarm, ms-usuarios y ms-compras no tienen `ports:` publicados.
4. **Defensa en profundidad**: el token se reenvía y cada microservicio lo valida otra vez.
5. **Trazabilidad**: cada petición recibe `X-Request-Id`, que se propaga al backend y queda en el log
   junto con la réplica que atendió (`destino=10.20.x.x:8082`), útil para demostrar el balanceo al escalar.
6. **Resiliencia**: `retry(2)` en peticiones GET si una réplica falla; CORS configurable.

Opcionalmente, delante de este gateway se puede poner **AWS API Gateway (HTTP API) con el Lambda
Authorizer JWT** del repo `lambda-compras` (ver `infra-despliegue/scripts/aws/provision-apigateway.sh`).

## Variables

`JWT_SECRET`, `EUREKA_URL`, `EUREKA_ENABLED`, `USUARIOS_URI`, `COMPRAS_URI`, `CORS_ALLOWED_ORIGINS`.

CI/CD: build + test → imagen → rolling update en Swarm → healthcheck. Mismos secrets que eureka-server.
