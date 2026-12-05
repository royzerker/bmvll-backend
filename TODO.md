# TODO — Fase 1 (bmvll-backend)

Checklist de la primera fase del backend (catálogo + préstamo/devolución), antes de pasar a historial completo, PRs y release (APF2). Estado actualizado según lo implementado en el repositorio.

## 1. Modelamiento de datos
- [x] Definir colecciones `users`, `categories`, `books`, `copies`, `loans`, `fines`, `reservations` — nombres y campos en inglés (ver [`docs/MODELADO.md`](./docs/MODELADO.md)).
- [x] Roles integrados en `users.role` (`ADMIN`, `LIBRARIAN`, `MEMBER`) desde el diseño — no requiere migración futura.
- [x] Catálogo (`books`) separado del inventario físico (`copies`) para que sea escalable (multi-copia, multi-sede).
- [x] **Decisión: staff (`ADMIN`/`LIBRARIAN`) y socios comparten la colección `users`** — no se crea una colección `staff` separada; el acceso al back-office se modela con `role`, no con una entidad distinta.
- [x] **Decisión: login real con JWT (Spring Security), solo para `ADMIN`/`LIBRARIAN`** — `MEMBER` no tiene login en esta fase (ver rama `feature/jwt-auth`).

## 2. Capa de dominio (Java)
- [x] `User` (`@Document("users")`)
- [x] `Category` (`@Document("categories")`)
- [x] `Book` (`@Document("books")`)
- [x] `Copy` (`@Document("copies")`)
- [x] `Loan` (`@Document("loans")`)
- [ ] `Fine` (`@Document("fines")`) — fuera de esta fase
- [ ] `Reservation` (`@Document("reservations")`) — fuera de esta fase
- [x] Enums de `User`: `UserRole`, `UserStatus`, `DocumentType`
- [x] Enums de inventario y préstamos: `CopyStatus`, `CopyCondition`, `LoanStatus`
- [ ] Enums de multas y reservas: `FineReason`, `FineStatus`, `ReservationStatus` — junto con `Fine` y `Reservation`

## 3. Repositorios (Spring Data MongoDB)
- [x] `UserRepository`
- [x] `CategoryRepository`
- [x] `BookRepository`
- [x] `CopyRepository` (query por `bookId` + `status`)
- [x] `LoanRepository` (query por `userId`, por `status`)
- [ ] `FineRepository`, `ReservationRepository` — cuando se implementen esas features

## 4. Servicios (reglas de negocio)
- [x] `BookService`: alta de libro, listar catálogo con disponibilidad (`count(copies AVAILABLE)` por libro)
- [x] `LoanService`: registrar préstamo (busca copy `AVAILABLE`, la marca `LOANED`), registrar devolución (libera la copy, marca `loan` como `RETURNED`)
- [x] Cálculo de `OVERDUE` al consultar (`dueDate < hoy` y `status = ACTIVE`)
- [ ] `FineService`, `ReservationService` — fuera de esta fase, el modelo ya las soporta

## 5. Endpoints REST
- [x] `POST /api/auth/login` — login de `ADMIN`/`LIBRARIAN`, devuelve JWT
- [x] `POST /api/auth/register` — solo `ADMIN`, crea cuentas `ADMIN`/`LIBRARIAN`
- [x] `GET /api/books` — catálogo con disponibilidad calculada (queda público, sin JWT)
- [x] `POST /api/loans` — registrar préstamo (requiere JWT `ADMIN`/`LIBRARIAN`)
- [x] `PATCH /api/loans/{id}/return` — registrar devolución (requiere JWT `ADMIN`/`LIBRARIAN`)
- [x] `GET /api/loans?userId={id}` — historial de préstamos por usuario (sin `userId` devuelve los préstamos activos)
- [x] `GET /api/books/search?title=` — búsqueda por título (APF2)

## 6. Seguridad / roles
- [x] Modelo ya soporta roles (`users.role`) y tiene `passwordHash` reservado.
- [x] Login con JWT (Spring Security) para `ADMIN`/`LIBRARIAN`; `MEMBER` sin login por ahora.
- [x] `SecurityConfig`: `/api/auth/login` público, `GET /api/books|categories` público, `/api/auth/register` solo `ADMIN`, resto requiere `ADMIN`/`LIBRARIAN`.
- [x] `JwtAuthenticationFilter` valida el token y re-verifica `status = ACTIVE` contra la BD en cada request (no confía solo en los claims).
- [x] Bootstrap de un ADMIN inicial vía `.env` (`BOOTSTRAP_ADMIN_EMAIL`/`BOOTSTRAP_ADMIN_PASSWORD`) — solo dev/local, deshabilitado en el perfil `test`.

## 7. Pruebas
- [x] Test de contexto (`BackendApplicationTests`) — perfil `test` evita tocar Mongo real al arrancar.
- [x] `JwtServiceTest` — genera/valida token, rechaza firma distinta y token expirado.
- [x] Test de `LoanService` (caso: libro sin disponibilidad → rechaza el préstamo)
- [x] Tests de `BookService`, `CopyService` y `MemberService`
- [x] Test de `CategoryService` (`CategoryServiceTest`) — alta, duplicados, actualización y baja lógica
- [ ] Test de `AuthService` (login con credenciales inválidas, registro con email duplicado o rol no permitido)

## 8. Fuera de alcance de esta fase (queda para APF2)
- Historial de préstamos por usuario en frontend
- Pull Requests como flujo de integración
- Release identificable
- Tablero de gestión de tareas