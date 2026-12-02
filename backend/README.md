# Backend — ConectaUCE API

Java 21 / Spring Boot 4.1.2 / PostgreSQL 17.

## Ejecutar

1. Desde la raíz: `docker compose up -d postgres`.
2. Desde `backend/`: `mvn spring-boot:run`.
3. Probar `GET http://localhost:8080/api/v1/health`.

## Pruebas

```bash
mvn test                                          # todas (no necesitan base de datos)
mvn test -Dtest=AuthServiceTest                   # una clase
mvn test -Dtest=AuthServiceTest#shouldBlockAfterRepeatedFailures   # un método
mvn verify                                        # lo que ejecuta la CI
```

## Estructura

Monolito modular con Domain-Driven Design: un paquete por contexto delimitado (`identidad`, y en el futuro `muro`, `foro`, `clasificados`, `moderacion`) más el kernel compartido `shared`. Cada contexto se divide en `domain`, `application`, `infrastructure` e `interfaces/rest`. Las reglas y el ejemplo de cómo agregar un contexto están en [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md).

```text
com.conectauce
├── shared/       # DomainException, ApiError, GlobalExceptionHandler, salud, seguridad, CORS, Clock
└── identidad/
    ├── domain/          # AppUser, RefreshToken, InstitutionalEmail, IdentityErrors, puertos de repositorio
    ├── application/     # AuthService, LoginAttemptService, puertos TokenProvider y PasswordHasher
    ├── infrastructure/  # Adaptadores JPA, JwtTokenProvider, BCryptPasswordHasher, DevUserSeeder
    └── interfaces/rest/ # AuthController y DTO
```

## Configuración

Las propiedades se leen desde variables de entorno. Consulta `.env.example` como referencia. No cargues `.env` en Git.

## Seguridad

Son públicos los endpoints de salud y `POST` de `login`, `refresh` y `logout`. El resto requiere `Authorization: Bearer <accessToken>`. Aún faltan el registro, la verificación por correo y la recuperación de cuenta.

## Autenticación

### Decisiones (issue #1)

**JWT en lugar de sesión en servidor.** Web, móvil y escritorio consumen la misma API; un token en `Authorization: Bearer` funciona igual en los tres, sin cookies ni protección CSRF. Sigue lo previsto en `docs/ARCHITECTURE.md`: access token corto y refresh token. La contrapartida es que un access token no se puede revocar antes de vencer; por eso dura 15 minutos y el refresh token se guarda (como hash) en la base de datos.

**El login exige cuenta verificada desde ya.** Requiere correo `@uce.edu.ec`, `email_verified = true` y estado `ACTIVE`; si no, responde 403. El envío del correo de verificación y el registro quedan para otro issue. Mientras tanto, solo entran cuentas verificadas en la base, como el usuario de prueba.

**Almacenamiento en el cliente (por acordar en el issue #2).** La API entrega ambos tokens en el cuerpo. `docs/ARCHITECTURE.md` indica no guardar tokens sensibles en `localStorage`. Para que la web conserve la sesión al recargar se puede usar `sessionStorage` (solo dura mientras la pestaña esté abierta) o cambiar la API para enviar el refresh token en una cookie `HttpOnly`.

### Endpoints

| Método | Ruta | Cuerpo | Respuesta |
|---|---|---|---|
| POST | `/api/v1/auth/login` | `{"email","password"}` | 200: tokens y usuario |
| POST | `/api/v1/auth/refresh` | `{"refreshToken"}` | 200: tokens nuevos |
| POST | `/api/v1/auth/logout` | `{"refreshToken"}` | 204 |
| GET | `/api/v1/auth/me` | — | 200: usuario actual |

Respuesta de `login` y `refresh`:

```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "refreshToken": "<token opaco>",
  "user": {"id": "<uuid>", "email": "prueba@uce.edu.ec", "fullName": "Usuario de Prueba",
           "role": "STUDENT", "faculty": null, "career": null, "avatarUrl": null}
}
```

Errores (`timestamp`, `status`, `code`, `message`, `path`, `fieldErrors`):

| HTTP | `code` | Cuándo |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Campos vacíos o correo que no es `@uce.edu.ec` (RN-01) |
| 400 | `MALFORMED_REQUEST` | JSON inválido |
| 401 | `INVALID_CREDENTIALS` | Correo o contraseña incorrectos |
| 401 | `INVALID_REFRESH_TOKEN` | Refresh token inválido, usado o vencido |
| 401 | `UNAUTHORIZED` | Falta el access token o no es válido |
| 403 | `ACCOUNT_NOT_VERIFIED` | Cuenta sin verificar |
| 403 | `ACCOUNT_SUSPENDED` | Cuenta suspendida |
| 429 | `TOO_MANY_ATTEMPTS` | 5 fallos seguidos con el mismo correo (15 minutos) |

- El access token (JWT HS256) dura 15 minutos y el refresh token 7 días.
- El refresh token se usa una sola vez. Reutilizarlo cierra todas las sesiones del usuario, así que el cliente no debe lanzar dos `refresh` a la vez.
- `logout` revoca el refresh token; el access token ya emitido sigue valiendo hasta vencer y el cliente debe borrarlo.
- El límite de intentos vive en memoria: se reinicia con la aplicación y no se comparte entre instancias.

## Usuario de prueba

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Crea `prueba@uce.edu.ec` con contraseña `ConectaUCE_dev_2026` (configurable con `DEV_USER_EMAIL` y `DEV_USER_PASSWORD`).

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"prueba@uce.edu.ec","password":"ConectaUCE_dev_2026"}'
```

### Página de prueba

Con el backend en marcha, desde la raíz del repo:

```bash
npm install
npm run dev:web
```

Abre http://localhost:5173/auth-test.html. Permite iniciar sesión, ver el usuario y el contenido del JWT, renovar el token y cerrar sesión. El botón **Ejecutar todo** comprueba los criterios del issue #1 uno por uno. Es solo para desarrollo: no entra en el build de producción y no reemplaza la pantalla de login real (issue #2).

## Migraciones

Flyway administra el esquema en `src/main/resources/db/migration`. Nunca edites una migración que ya se haya ejecutado en un entorno compartido; crea otra migración con el siguiente número.
