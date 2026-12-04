# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

ConectaUCE es una red social universitaria (Universidad Central del Ecuador). Todo el proyecto (código, comentarios, mensajes de error, documentación y commits) está en **español**; mantener ese idioma.

## Comandos

### Base de datos
```bash
docker compose up -d postgres      # PostgreSQL 17 en localhost:5433
```
El puerto 5433 es el valor por defecto en `compose.yaml`, `application.yml` y ambos `.env.example`.

### Backend (`backend/`, Java 21, Maven, sin wrapper `mvnw`)
```bash
mvn spring-boot:run                                         # API en http://localhost:8080
mvn spring-boot:run -Dspring-boot.run.profiles=dev          # + usuario de prueba prueba@uce.edu.ec / ConectaUCE_dev_2026
mvn test                                                    # pruebas
mvn test -Dtest=AuthServiceTest                             # una clase
mvn test -Dtest=AuthServiceTest#nombreDelMetodo             # un método
mvn --batch-mode verify                                     # lo mismo que ejecuta la CI
```
Las pruebas no necesitan base de datos: casos de uso con puertos simulados (Mockito) y `@WebMvcTest` importando la configuración de seguridad real (`SecurityConfig`, `JwtConfig`, `SecurityErrorHandler`, `JwtTokenProvider`, `ClockConfig`). Si se agrega un bean que esos controladores necesitan, hay que añadirlo al `@Import` de `AuthControllerTest`.

### Frontend (npm workspaces, desde la raíz; Node >= 22.13)
```bash
npm install
npm run dev:web          # Vite en :5173 (strictPort), proxy de /api y /actuator a :8080
npm run build:web        # tsc -b && vite build
npm run typecheck:web
npm run typecheck:mobile
npm run dev:mobile       # Metro con dev client (requiere development build previo)
npm run android --workspace @conectauce/mobile
npm run dev:desktop      # Tauri; requiere dev:web corriendo
npm run build:desktop    # requiere build:web previo (usa apps/web/dist)
```
La CI de frontend ejecuta `npm install`, `npm run build:web` y `npm run typecheck:mobile`. No hay linter ni pruebas en el frontend.

`http://localhost:5173/auth-test.html` es una página de prueba del login (solo desarrollo, no entra en el build de producción).

## Arquitectura

Monorepo con un **monolito modular Spring Boot organizado con DDD** como única fuente de verdad y tres clientes que consumen la misma API REST (`/api/v1`). La guía completa está en `docs/ARCHITECTURE.md`.

### Backend: contextos y capas
Paquetes de primer nivel bajo `com.conectauce`: `shared` (kernel compartido) y un paquete por contexto delimitado. Hoy existen `identidad` y `foro` (categorías y preguntas; faltan respuestas/Respuesta Útil y búsqueda); los previstos son `muro`, `clasificados`, `moderacion`. Cada contexto tiene:

- `domain/model`: entidades/agregados con comportamiento (`AppUser.assertCanSignIn()`, `RefreshToken.isExpiredAt()`), value objects (`InstitutionalEmail`) y enums. Las entidades llevan anotaciones JPA (decisión pragmática documentada).
- `domain/repository`: puertos (interfaces sin Spring Data).
- `domain/<Contexto>Errors`: fábricas de `DomainException` con `code` estable (p. ej. `IdentityErrors.invalidCredentials()`).
- `application`: casos de uso (`AuthService`), con `@Service`/`@Transactional`; `application/port` define puertos técnicos (`TokenProvider`, `PasswordHasher`). Devuelve objetos de dominio o resultados propios (`AuthSession`), nunca DTO HTTP.
- `infrastructure`: adaptadores. En `persistence`, una interfaz Spring Data `package-private` (`SpringData...Repository`) envuelta por un adaptador `Jpa...Repository` que implementa el puerto del dominio.
- `interfaces/rest`: controladores y DTO request/response (`UserResponse.from(AppUser)`); la validación con Bean Validation vive aquí.

Un contexto no importa clases de otro (solo de `shared`); entre contextos se referencia por `UUID`. `V1__initial_schema.sql` ya contiene las tablas de muro y foros sin código Java todavía.

### Errores
El dominio lanza `DomainException(Type, code, message)`, sin HTTP. `shared/interfaces/rest/GlobalExceptionHandler` traduce `Type` a estado (`UNAUTHENTICATED→401`, `FORBIDDEN→403`, `NOT_FOUND→404`, `CONFLICT→409`, `RATE_LIMITED→429`, `VALIDATION→400`) y responde con `ApiError` (`timestamp`, `status`, `code`, `message`, `path`, `fieldErrors`). Los 401/403 de Spring Security salen con el mismo formato desde `SecurityErrorHandler`.

### Paginación
Mecanismo compartido en `shared` (`PageRequest.of(page, size, sort, allowedSortFields)` valida y normaliza; `Page<T>` es el resultado de dominio que devuelven los casos de uso; `PageResponse<T>` es el DTO HTTP). `size` por defecto 20, máximo 50; `page` base 0; `sort` es `"campo"` o `"campo,asc|desc"` validado contra los campos permitidos por el recurso. Entradas inválidas lanzan `DomainException(VALIDATION, ...)` vía `PaginationErrors`.

### Autenticación (contrato completo en `backend/README.md`)
- Access token JWT HS256 (15 min) emitido por `JwtTokenProvider`; el backend actúa como resource server y el claim `role` se mapea a `ROLE_STUDENT|MODERATOR|ADMIN` en `SecurityConfig`. El `sub` es el `UUID` del usuario.
- Refresh token opaco de un solo uso (7 días), guardado solo como hash SHA-256. Reutilizar uno ya usado revoca todas las sesiones del usuario.
- Públicos: `/api/v1/health`, `/actuator/health` y `POST /api/v1/auth/{login,refresh,logout}` (en estas rutas se ignora el bearer a propósito). Todo endpoint público nuevo se añade explícitamente en `SecurityConfig`.
- Login exige correo `@uce.edu.ec` (`InstitutionalEmail`), `email_verified = true` y estado `ACTIVE`. `LoginAttemptService` limita intentos en memoria.
- Sin `JWT_SECRET` se genera una clave aleatoria en cada arranque; si se define, debe tener >= 32 bytes.
- Registro, verificación por correo y recuperación de cuenta aún no existen.

### Base de datos
- Esquema gestionado solo por Flyway (`backend/src/main/resources/db/migration`); Hibernate en `ddl-auto: validate`, así que toda entidad nueva necesita migración.
- Nunca editar una migración aplicada: crear `V<n+1>__descripcion.sql`, revisando antes que el número no esté usado en otra rama.
- IDs UUID, fechas `TIMESTAMPTZ` en UTC, `open-in-view: false`.

### Clientes
- `apps/web`: React 19 + Vite; también es el frontend que Tauri empaqueta. Usa `VITE_API_BASE_URL` (vacío en desarrollo → proxy de Vite).
- `apps/mobile`: Expo + expo-router con UI propia. URL de la API en `src/config/api.ts` (`EXPO_PUBLIC_API_URL`; por defecto `10.0.2.2:8080` en Android).
- `apps/desktop`: solo el contenedor Tauri 2; la CSP de `tauri.conf.json` limita `connect-src`, revisarla si cambia el host de la API.
- `packages/contracts`: tipos TS consumidos directamente desde `src/index.ts` (sin build). Deben coincidir con los DTO de `interfaces/rest`; solo se agregan tipos de endpoints que ya existen.

## Convenciones del equipo
- Ramas `feature/<modulo>-<descripcion>` y `fix/<descripcion>`; PR hacia `develop` (no push directo a `main`).
- Commits: `feat:`, `fix:`, `docs:`, `test:`, `refactor:`, `chore:`.
- `docs/ROADMAP.md` lleva el estado de los sprints; marcar las casillas en el PR que completa la tarea.
- No guardar tokens en `localStorage` ni secretos en variables `EXPO_PUBLIC_*`.
- Las respuestas de la API no exponen hashes de contraseña, tokens ni entidades.
