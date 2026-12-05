# Infraestructura y Despliegue de Pruebas (Staging)

## 1. Proveedor elegido y justificación

Se eligió **Render** (plan gratuito / académico) mediante el manifiesto raíz [`render.yaml`](../render.yaml) para los tres componentes:

1. **Backend (`conectauce-api-staging`):** Servicio web Docker (`backend/Dockerfile`, Java 21 + Spring Boot) con health check en `/api/v1/health`.
2. **Base de datos (`conectauce-db-staging`):** PostgreSQL administrado compatible con Flyway (`V1__initial_schema.sql`, `V2__refresh_token.sql`, `V3__moderacion_schema.sql`).
3. **Frontend Web (`conectauce-web-staging`):** Static Site compilado desde `apps/web/dist` (también disponible en contenedor mediante `apps/web/Dockerfile`).

> Alternativa equivalente: Railway (PostgreSQL + Docker) y Vercel (`apps/web`).

## 2. Secretos y variables de entorno (nunca en el repositorio)

Configurar en el panel del proveedor (Render → **Environment**) y en GitHub (**Settings → Secrets and variables → Actions**):

| Variable / Secreto | Dónde se configura | Descripción |
|---|---|---|
| `JWT_SECRET` | Backend (Render) | Clave HMAC-SHA256 de al menos 32 bytes (`openssl rand -base64 48`). |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Backend (Render) | Credenciales de conexión a PostgreSQL (inyectadas desde `conectauce-db-staging`). |
| `CORS_ALLOWED_ORIGINS` | Backend (Render) | URL pública del frontend web (p. ej. `https://conectauce-web-staging.onrender.com`). |
| `VITE_API_BASE_URL` | Web (Render) | URL pública de la API backend (p. ej. `https://conectauce-api-staging.onrender.com`). |
| `RENDER_DEPLOY_HOOK_BACKEND` | GitHub Secrets | Deploy Hook URL del servicio backend en Render. |
| `RENDER_DEPLOY_HOOK_WEB` | GitHub Secrets | Deploy Hook URL del servicio web en Render. |
| `STAGING_API_URL` | GitHub Secrets | URL base pública del backend para verificar `/api/v1/health` tras el despliegue. |

## 3. Cómo desplegar

- **Automático:** Cada `push` (o merge de PR) hacia `develop` ejecuta [`.github/workflows/deploy-staging.yml`](../.github/workflows/deploy-staging.yml), corre `mvn verify` + `npm run build:web` y dispara los Deploy Hooks en Render.
- **Manual:** Desde GitHub → **Actions** → **Deploy Staging (develop)** → **Run workflow**, o localmente con Docker:
  ```bash
  docker build -t conectauce-api ./backend
  docker build -t conectauce-web -f ./apps/web/Dockerfile .
  ```

## 4. Cómo ver logs y verificar salud

- **Logs en Render:** Render Dashboard → `conectauce-api-staging` → pestaña **Logs** (muestra arranque de Spring Boot, migraciones Flyway y peticiones HTTP).
- **Verificación de salud:**
  ```bash
  curl -i https://<tu-backend-staging>/api/v1/health
  ```
  Debe responder `HTTP/1.1 200` con `{"application":"ConectaUCE API","status":"UP",...}`.
