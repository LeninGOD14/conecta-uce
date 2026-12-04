# Arquitectura de ConectaUCE

## Principio

Un único backend (**monolito modular**) organizado con **Domain-Driven Design** y una API REST centralizada. Los clientes web, móvil y escritorio no acceden directamente a PostgreSQL: toda operación pasa por el backend, que es la única fuente de verdad y aplica los permisos.

```text
React Web ───────────────┐
                         │
Expo Android / iOS ──────┼── HTTPS / JSON ──> Spring Boot API ──> PostgreSQL
                         │                         │
Tauri Desktop (Web) ─────┘                         └── Email / almacenamiento de archivos (pendiente)
```

## Backend: contextos delimitados

Cada contexto delimitado (*bounded context*) es un paquete de primer nivel bajo `com.conectauce`:

| Contexto | Paquete | Estado |
|---|---|---|
| Kernel compartido | `shared` | Implementado: errores, salud, seguridad, CORS, reloj |
| Identidad | `identidad` | Login, refresh, logout y `/me`. Faltan registro, verificación y recuperación |
| Muro | `muro` | Pendiente (las tablas ya existen en `V1`) |
| Foros | `foro` | Categorías, preguntas (HU03, RN-03) y búsqueda/filtros (HU06). Falta respuestas/Respuesta Útil |
| Clasificados | `clasificados` | Pendiente |
| Moderación | `moderacion` | Pendiente |

Un contexto no importa clases de otro contexto, salvo de `shared`. Para relacionar datos entre contextos se usa el identificador (`UUID userId`), no la entidad: por ejemplo, una publicación del muro guarda `authorId`, no un `AppUser`.

## Capas dentro de cada contexto

```text
identidad/
├── domain/            # Modelo y reglas de negocio. No depende de Spring web ni de otras capas.
│   ├── model/         # Entidades, agregados, value objects y enums (AppUser, RefreshToken, InstitutionalEmail)
│   ├── repository/    # Puertos de persistencia (interfaces)
│   └── IdentityErrors # Errores de negocio del contexto (DomainException)
├── application/       # Casos de uso (AuthService). Orquesta el dominio y define transacciones.
│   └── port/          # Puertos hacia servicios técnicos (TokenProvider, PasswordHasher)
├── infrastructure/    # Adaptadores: JPA, JWT, BCrypt, datos de desarrollo
│   ├── persistence/   # Implementan domain/repository con Spring Data (clases package-private)
│   ├── security/
│   └── seed/
└── interfaces/
    └── rest/          # Controladores y DTO de entrada/salida (request/response)
```

Dirección de las dependencias: `interfaces → application → domain ← infrastructure`.

Reglas:

- **domain** contiene las reglas (por ejemplo, `AppUser.assertCanSignIn()`), no los servicios. No conoce HTTP ni Spring Data.
- **application** no conoce HTTP: recibe tipos simples o comandos y devuelve objetos de dominio o resultados propios (`AuthSession`). Solo depende de interfaces (puertos), nunca de adaptadores concretos.
- **interfaces/rest** valida la entrada (Bean Validation), llama al caso de uso y convierte el resultado a DTO (`UserResponse.from(...)`). No contiene reglas de negocio ni expone entidades.
- **infrastructure** implementa los puertos. Los repositorios Spring Data son `package-private` y solo los usa su adaptador.

### Decisiones pragmáticas

- **Entidades JPA en el dominio.** `AppUser` y `RefreshToken` llevan anotaciones JPA en lugar de tener un modelo de persistencia separado con mapeadores. Evita duplicar cada clase mientras el proyecto es un prototipo. Si el modelo de dominio y la tabla empiezan a divergir, se separan.
- **`@Service` y `@Transactional` en application.** Se acepta la dependencia de Spring en los casos de uso.
- **Errores de negocio sin HTTP.** El dominio lanza `DomainException` con un tipo (`UNAUTHENTICATED`, `FORBIDDEN`, `NOT_FOUND`, `CONFLICT`, `RATE_LIMITED`, `VALIDATION`) y un `code`. `shared/interfaces/rest/GlobalExceptionHandler` traduce el tipo a estado HTTP.

### Kernel compartido (`shared`)

- `shared/domain`: `DomainException`, `PageRequest` y `Page<T>` (paginación).
- `shared/interfaces/rest`: `ApiError`, `PageResponse<T>`, `GlobalExceptionHandler`, `HealthController`.
- `shared/infrastructure/security`: `SecurityConfig` (rutas públicas, resource server JWT), `JwtConfig`, `JwtProperties`, `SecurityErrorHandler` (401/403 con formato `ApiError`).
- `shared/infrastructure/config`: `CorsConfig`, `ClockConfig` (un `Clock` inyectable para probar reglas con fechas).

### Cómo agregar un contexto nuevo (ejemplo: muro)

1. Crear `com.conectauce.muro` con las cuatro capas.
2. Modelar el agregado en `domain/model` y su puerto en `domain/repository`.
3. Escribir el caso de uso en `application`, obteniendo el usuario actual por `UUID` (claim `sub` del JWT).
4. Implementar el puerto en `infrastructure/persistence` y el controlador en `interfaces/rest`.
5. Si la tabla no existe, crear la siguiente migración Flyway.
6. Agregar los tipos de la API en `packages/contracts`.

### Ejemplo: listar con paginación compartida

```java
// application: el caso de uso recibe PageRequest y devuelve Page<T> (no un DTO HTTP)
public Page<Publicacion> listar(PageRequest pageRequest) {
    List<Publicacion> items = repository.findAll(pageRequest);
    long total = repository.count();
    return Page.of(items, pageRequest, total);
}

// interfaces/rest: el controlador valida page/size/sort y arma el PageResponse
@GetMapping
public PageResponse<PublicacionResponse> listar(
        @RequestParam(required = false) Integer page,
        @RequestParam(required = false) Integer size,
        @RequestParam(required = false) String sort) {
    PageRequest pageRequest = PageRequest.of(page, size, sort, Set.of("createdAt", "title"));
    return PageResponse.from(service.listar(pageRequest), PublicacionResponse::from);
}
```

`PageRequest.of` valida `page`, `size` y `sort` contra los campos permitidos por el recurso y lanza `DomainException` (tipo `VALIDATION`) si algo no es válido; `GlobalExceptionHandler` lo traduce a `400` con `ApiError`.

## Clientes

- `apps/web`: React DOM; es el cliente de navegador y el frontend que Tauri carga en escritorio.
- `apps/mobile`: React Native + Expo para Android e iOS (interfaz nativa propia; comparte contratos y API con web).
- `apps/desktop`: Tauri 2 empaqueta la web; no implementa lógica de negocio. Usa un icono provisional.
- `packages/contracts`: tipos TypeScript de los cuerpos de la API. Deben coincidir con los DTO de `interfaces/rest`. No contiene secretos ni lógica.

## Contrato de API

- Prefijo: `/api/v1`.
- Formato: JSON UTF-8.
- Fechas: ISO-8601 en UTC.
- Identificadores: UUID.
- Paginación: query params `page` (base 0, por defecto 0), `size` (por defecto 20, máximo 50) y `sort` (`campo` o `campo,asc|desc`); la respuesta es `PageResponse<T>` (`items`, `page`, `size`, `totalItems`, `totalPages`). `page`/`size`/`sort` inválidos responden `400` con `ApiError` (`INVALID_PAGE`, `INVALID_SIZE`, `INVALID_SORT_FIELD`, `INVALID_SORT_DIRECTION`).
- Errores: formato uniforme (`timestamp`, `status`, `code`, `message`, `path`, `fieldErrors`).
- Autenticación: access token JWT de 15 minutos en `Authorization: Bearer` y refresh token opaco de un solo uso (7 días). Detalles en [backend/README.md](../backend/README.md). No guardar tokens en `localStorage` ni en variables `EXPO_PUBLIC_*`.

## Modelo de datos

- `V1__initial_schema.sql`: usuario, muro (publicaciones, comentarios, reacciones) y foros (categorías, preguntas, respuestas, votos).
- `V2__refresh_token.sql`: refresh tokens del login.
- `V3__forum_question_search.sql`: columna generada `search_vector` (tsvector) e índice GIN sobre `forum_question` para la búsqueda de texto completo (HU06).

Hibernate valida el esquema (`ddl-auto: validate`): cada entidad nueva necesita su migración. Las migraciones aplicadas no se editan; los cambios van en una migración nueva con el siguiente número.

## Consideraciones de multiplataforma

1. El servidor aplica los permisos independientemente del cliente.
2. No asumir que un correo `@uce.edu.ec` está verificado solo por su dominio: debe completarse un desafío por correo.
3. Web y Tauri comparten la aplicación React web; móvil usa UI nativa con Expo.
4. Adaptar subida de imágenes, permisos de cámara, notificaciones y enlaces profundos por plataforma.
5. Publicar escritorio y móvil solo cuando los flujos principales y las políticas de privacidad estén probados.
