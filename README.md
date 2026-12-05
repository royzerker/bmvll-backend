# bmvll-backend

![CI](https://github.com/royzerker/bmvll-backend/actions/workflows/ci.yml/badge.svg)
![Docker publish](https://github.com/royzerker/bmvll-backend/actions/workflows/docker-publish.yml/badge.svg)

API REST del **Sistema de gestión de préstamos de la Biblioteca Municipal Mario Vargas Llosa** (Villa El Salvador, Lima). La biblioteca registraba sus préstamos en un cuaderno: los vecinos no sabían si un libro estaba disponible ni cuándo debían devolverlo. Este sistema publica el catálogo con su disponibilidad, registra préstamos y devoluciones, avisa los vencidos por WhatsApp y da indicadores al personal.

Proyecto del curso **Herramientas de Desarrollo** (UTP, 2026-II). El frontend está en [royzerker/bmvll-app](https://github.com/royzerker/bmvll-app).

## Integrantes

| Integrante | Código | GitHub |
|---|---|---|
| Roy Cerdán Díaz | U22320374 | @royzerker |
| Diana Carolina Jeremias Arevalo | U24309343 | @diannacarolinna |
| Gustavo Miguel Alvaro Garcia | U23272482 | @Gostavo0208 |

## Enlaces

| Qué | URL |
|---|---|
| Aplicación (frontend) | https://bmvll.razorstack.dev |
| API | https://api-bmvll.razorstack.dev |
| Swagger UI | https://api-bmvll.razorstack.dev/swagger-ui/index.html |
| Especificación OpenAPI | https://api-bmvll.razorstack.dev/v3/api-docs |
| Imagen Docker | `ghcr.io/royzerker/bmvll-backend` |

## Estado del proyecto

**Versión final v1.0.0.** Funcionalidades:

- Inicio de sesión del personal con JWT y roles `ADMIN` y `LIBRARIAN`; cuentas del personal (solo ADMIN).
- Categorías, catálogo con búsqueda, portadas y libros más prestados (público).
- Inventario de ejemplares por libro y su estado.
- Socios adultos y menores con apoderado.
- Préstamos (7 días para menores, 14 para adultos), devoluciones, vencidos con días de retraso y enlace de recordatorio por WhatsApp.
- Indicadores para el panel: préstamos activos, vencidos, a tiempo, retraso promedio, por categoría y por tipo de socio.

## Arquitectura

```mermaid
flowchart LR
  U[Vecino / personal] -->|HTTPS| CF[Cloudflare]
  CF --> NX[nginx del servidor<br/>Let's Encrypt]
  NX -->|bmvll.razorstack.dev| APP[app: nginx + React<br/>ghcr.io/royzerker/bmvll-app]
  NX -->|api-bmvll.razorstack.dev| API[api: Spring Boot<br/>ghcr.io/royzerker/bmvll-backend]
  APP -->|/api| API
  API --> DB[(MongoDB Atlas)]
```

Capas del backend: `controller` (REST) → `service` (reglas de negocio) → `repository` (Spring Data MongoDB) → `model`. La seguridad (`security`, `config/SecurityConfig`) valida el JWT en cada petición; los errores salen como JSON `{status, error, message}` (`config/ApiExceptionHandler`).

## Estructura

```
src/main/java/com/bmvll/backend/
  config/        seguridad, OpenAPI, seed del catálogo y manejo de errores
  controller/    endpoints REST (auth, books, categories, copies, loans, members, stats)
  dto/           peticiones y respuestas (records)
  model/         documentos de MongoDB y enums
  repository/    repositorios Spring Data
  security/      filtro y servicio JWT
  service/       reglas de negocio
src/test/        pruebas unitarias (JUnit 5 + Mockito)
deploy/          docker-compose.yml de la solución (api + app)
.github/workflows/ ci.yml, release.yml, docker-publish.yml
```

## Requisitos

- Java 17 y Maven (o el wrapper `./mvnw`).
- MongoDB (local o Atlas).
- Docker y Docker Compose para ejecutar en contenedores.

## Variables de entorno

Copia `.env.example` a `.env`:

| Variable | Uso |
|---|---|
| `MONGODB_URI` | Cadena de conexión a MongoDB |
| `JWT_SECRET` | Clave para firmar los tokens (mínimo 256 bits) |
| `JWT_EXPIRATION_MS` | Duración del token (por defecto 8 h) |
| `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD` | Administrador inicial |
| `SEED_ENABLED`, `SEED_USER_PASSWORD` | Catálogo de ejemplo y cuentas de prueba |

## Ejecutar en local

```bash
./mvnw spring-boot:run          # API en http://localhost:8080
./mvnw test                     # pruebas
```

## Ejecutar con contenedores

Solución completa (API + frontend) con las imágenes publicadas:

```bash
cp .env.example deploy/.env     # completar las variables
docker compose -f deploy/docker-compose.yml up -d
# app: http://localhost:3017   api: http://localhost:3016
```

Solo la API, construyendo la imagen:

```bash
docker build -t bmvll-backend .
docker run -p 8080:8080 --env-file .env bmvll-backend
```

El `Dockerfile` tiene dos etapas: Maven con Java 17 compila el `.jar` y una imagen JRE 17 lo ejecuta.

## CI/CD y despliegue

| Workflow | Cuándo | Qué hace |
|---|---|---|
| `ci.yml` | push y PR a `development` y `master` | `mvn verify`: compila y corre las pruebas |
| `release.yml` | tag `v*` | publica una release con el `.jar` y notas automáticas |
| `docker-publish.yml` | push a `master`, tag `v*` o manual | prueba, publica la imagen en GHCR, copia `deploy/docker-compose.yml` al servidor por SSH, actualiza el contenedor `api` y verifica que responda |

El servidor es un droplet de DigitalOcean con Docker Compose en `/home/ghost/apps/bmvll`. El nginx del host publica `bmvll.razorstack.dev → 127.0.0.1:3017` (app) y `api-bmvll.razorstack.dev → 127.0.0.1:3016` (API), con certificados de Let's Encrypt. Las credenciales viven en el `.env` del servidor; `MONGODB_URI` se actualiza desde un secret del repositorio.

## Flujo de trabajo

| Rama | Propósito |
|---|---|
| `master` | Versión estable; cada merge se despliega |
| `development` | Integración de funcionalidades |
| `feature/<nombre>`, `fix/<nombre>`, `docs/<nombre>` | Un cambio por rama, desde `development` |

Cada cambio parte de un issue con hito y responsable, se trabaja en su rama, se integra con un Pull Request que cierra el issue (`closes #n`) y pasa por CI. Las versiones se publican con un PR `development → master` y un tag `v*`.

## Endpoints principales

| Método y ruta | Acceso |
|---|---|
| `POST /api/auth/login` | público |
| `GET /api/books`, `/api/books/search`, `/api/books/featured`, `/api/categories` | público |
| `POST/DELETE /api/books`, `PATCH /api/books/{id}/cover`, `/api/copies` | personal |
| `GET/POST /api/members`, `GET/POST /api/loans`, `PATCH /api/loans/{id}/return` | personal |
| `GET /api/stats` | personal |
| `POST /api/auth/register`, `GET /api/auth/staff` | solo ADMIN |

Detalle completo en Swagger.
