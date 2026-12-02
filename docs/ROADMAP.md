# Roadmap

Estado al 1 de diciembre de 2026. Marcar las casillas en el mismo Pull Request que completa la tarea.

## Sprint 0 — Fundaciones
- [x] Monorepo y carpetas por aplicación.
- [x] Backend Spring Boot con endpoint de salud.
- [x] PostgreSQL local (puerto 5433) y primera migración Flyway.
- [x] Cliente web y cliente móvil mínimos.
- [x] Contenedor base de escritorio con Tauri.
- [x] Repositorio remoto con ramas `main` y `develop`.
- [x] CI de backend y frontend en GitHub Actions.
- [ ] Instalar dependencias y validar builds en el equipo de cada integrante.

## Sprint 1 — Arquitectura, diseño y contratos
- [x] Backend organizado por contextos delimitados con capas DDD (`docs/ARCHITECTURE.md`).
- [x] Manejo uniforme de errores (`ApiError` y `DomainException`).
- [x] Contratos TypeScript de salud y autenticación en `packages/contracts`.
- [ ] Wireframes responsive de muro y foros (en curso en `feature/design`, Figma).
- [ ] Definir reglas de moderación.
- [ ] Contratos de perfil, muro y foros.
- [ ] Paginación uniforme (`page`, `size`, `sort`).

## Sprint 2 — Identidad (contexto `identidad`)
- [x] Login con correo institucional `@uce.edu.ec` y JWT (issue #1).
- [x] Refresh token rotativo de un solo uso, logout y expiración de sesiones.
- [x] Límite de intentos fallidos de login (en memoria).
- [x] Rol del usuario en el token (`STUDENT`, `MODERATOR`, `ADMIN`).
- [ ] Pantalla de login en web y móvil, y almacenamiento de tokens por cliente (issue #2).
- [ ] Registro con correo institucional.
- [ ] Verificación por código o enlace enviado al correo.
- [ ] Recuperación de contraseña.
- [ ] Autorización por rol en los endpoints que lo requieran.
- [ ] Perfil básico del estudiante.

## Sprint 3 — Muro (contexto `muro`)
- [ ] Crear publicaciones de texto.
- [ ] Listar muro paginado.
- [ ] Comentar publicaciones.
- [ ] Reaccionar y retirar reacción.
- [ ] Validar permisos y pruebas.

## Sprint 4 — Foros (contexto `foro`)
- [ ] Categorías y filtros.
- [ ] Crear y listar preguntas.
- [ ] Responder preguntas.
- [ ] Marcar respuesta útil o aceptada.
- [ ] Búsqueda y paginación.

## Sprint 5 — Moderación y piloto (contexto `moderacion`)
- [ ] Reportar contenido.
- [ ] Cola de moderación y acciones auditables.
- [ ] Política de privacidad, retención y eliminación de cuenta.
- [ ] Pruebas con usuarios y correcciones de accesibilidad.

## Sprint 6 — Clasificados y publicación (contexto `clasificados`)
- [ ] Publicar y buscar artículos (hay un avance en `feature/mini-marketplace`; debe adaptarse a la estructura DDD antes de integrarse).
- [ ] Contacto directo comprador-vendedor.
- [ ] Adaptar fotos, notificaciones y deep links.
- [ ] Builds Android/iOS/Desktop y despliegue web.
