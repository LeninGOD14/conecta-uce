# Autenticación (Login)

## Endpoint
```
POST /api/v1/auth/login
```

### Descripción
Acepta las credenciales del usuario y, si son válidas, devuelve un **JWT** firmado con HS256 que se usará para autenticar las peticiones subsecuentes.

### Request body (JSON)
```json
{
  "email": "usuario@uce.edu.ec",
  "password": "contraseña"
}
```
- `email`: correo institucional del usuario (obligatorio, máximo 254 caracteres).
- `password`: contraseña en texto plano (obligatorio, máximo 128 caracteres).

### Response body (JSON) – éxito (200)
```json
{
  "accessToken": "<jwt-token>",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": {
    "id": "<uuid>",
    "institutionalEmail": "usuario@uce.edu.ec",
    "fullName": "Nombre Apellido",
    "faculty": "Facultad",
    "career": "Carrera",
    "avatarUrl": "https://...",
    "role": "STUDENT",
    "accountStatus": "ACTIVE",
    "emailVerified": true
  }
}
```
- `accessToken`: JWT que debe enviarse en el encabezado `Authorization: Bearer <token>`.
- `expiresIn`: tiempo de vida del token en segundos (se configura en `app.auth.jwt.access-token-ttl-seconds`).
- `user`: información básica del usuario autenticado.

### Códigos de error
| Código | Significado | Comentario |
|--------|--------------|------------|
| **401** | `UNAUTHORIZED` | Credenciales inválidas o usuario no encontrado. |
| **403** | `ACCOUNT_SUSPENDED` / `EMAIL_NOT_VERIFIED` | La cuenta está suspendida o el correo institucional no ha sido verificado (cuando la verificación está habilitada). |

### Ejemplo con `curl`
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email":"usuario@uce.edu.ec","password":"miClave"}'
```

### Configuración
El secreto y parámetros del JWT se configuran en `application.yml` bajo la clave `app.auth.jwt`:
```yaml
app:
  auth:
    jwt:
      secret: "cambio-esta-clave-por-una-de-32-bytes-o-mas"
      issuer: "conectauce-api"
      access-token-ttl-seconds: 3600
    require-email-verification: true   # opcional, habilita la verificación de correo
```

### Notas
- La firma del JWT utiliza HS256; el secreto debe tener al menos 32 bytes.
- El token se valida mediante `JwtAuthenticationConverter` configurado en `SecurityConfig`.
- Las excepciones `InvalidCredentialsException` y `AccountAccessDeniedException` se manejan globalmente en `GlobalExceptionHandler` para devolver los códigos HTTP correctos.
