# Equipo, responsabilidades y forma de trabajo

La documentación de negocio y dominio está en Confluence (espacio **ConectaUCE**, `CUCE`): <https://leninlul10.atlassian.net/wiki/spaces/CUCE/overview>. Las tareas se gestionan solo en **GitHub Issues**; no se usa Jira.

## Reparto por contexto

Cada integrante es dueño de un contexto delimitado (o de una parte transversal) de punta a punta: backend, contratos y pantallas web. Así cada uno puede avanzar sin pisar el código de otro, y los contextos solo se comunican por `UUID`, como indica `docs/ARCHITECTURE.md`.

| Integrante | GitHub | Rol | Es dueño de | Issues |
|---|---|---|---|---|
| Lenin Cabezas | `LeninGOD14` | Scrum Master y arquitecto | BC-01 Foros Académicos (dominio principal) y convenciones comunes de la API | #9, #22, #23, #24 |
| Cristofer Calero | `CristoferCaleroC` | Product Owner y líder de frontend | Decisiones de producto, base web, login web y BC-03 Muro | #8, #10, #2, #20, #21 |
| Bryan Flores | `BryanFlores-S` | DevOps y seguridad | Entorno de pruebas, autorización por rol, diseño en Figma y BC-05 Moderación | #11, #17, #19, #25, #26 |
| Ney Flores | `NeyAlejandro` | Full-stack | BC-02 Clasificados, recuperación de contraseña y cliente móvil | #3, #4, #15, #18 |
| Juan Mancero | `JuanZzz4` | QA y backend | BC-04 Identidad (login, registro, verificación, perfil) y estrategia de pruebas | #1, #13, #14, #16, #12 |

Revisiones de PR: Lenin revisa backend y arquitectura, Cristofer revisa frontend y Juan revisa pruebas. Un PR necesita al menos una aprobación de alguien distinto de su autor.

## Orden de trabajo

GitHub muestra en cada issue de qué otros issues depende ("Blocked by"). Un issue bloqueado no se empieza hasta que se cierren sus bloqueos.

| Etapa | Issues | Objetivo |
|---|---|---|
| 1. Fundaciones | #1 (PR #5), #8, #9, #10, #11, #12, #17, #19, #2, #13 | Login integrado, decisiones tomadas, convenciones comunes, base web, entorno de pruebas y diseño completo |
| 2. Primeras funcionalidades | #3, #14, #16, #18, #20, #22 | Clasificados adaptado a DDD, verificación de correo, perfil, móvil, primeras vistas de Muro y Foros |
| 3. Interacción | #4, #15, #21, #23, #24, #25 | Contacto en Clasificados, recuperación de contraseña, comentarios, Respuesta Útil, búsqueda y reportes |
| 4. Moderación y piloto | #26 | Cola de moderación auditada y pruebas con usuarios |

## Flujo de trabajo

1. Toma un issue asignado a ti que no esté bloqueado y muévelo a "en curso" comentando en él.
2. Crea la rama desde `develop`: `feature/<contexto>-<descripcion>` (por ejemplo `feature/foros-preguntas`).
3. Abre el PR **hacia `develop`** con `Closes #N` en la descripción y la plantilla completa.
4. Espera que la CI pase y al menos una aprobación. El merge lo hace el autor después de la aprobación.
5. `main` solo recibe `develop` al final de cada etapa, mediante un PR de entrega.

Las demás reglas (commits, capas DDD, migraciones, contratos) están en [CONTRIBUTING.md](CONTRIBUTING.md).
