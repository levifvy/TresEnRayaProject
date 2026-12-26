# Política de seguridad

## Versiones soportadas

| Versión / Rama | Soportada |
| --- | --- |
| `main` (última) | Sí |

## Cómo reportar una vulnerabilidad

Si detectas una vulnerabilidad de seguridad en este repositorio:

1. **No abras un issue público** con detalles explotables.
2. Repórtala de forma privada mediante **GitHub Security Advisories** (`Security` → `Report a vulnerability` en el repositorio) o contactando directamente con el propietario del repositorio.
3. Incluye una descripción clara del problema, pasos para reproducirlo y el impacto esperado.

Se revisará el reporte lo antes posible y se coordinará la corrección antes de su divulgación pública.

## Controles de seguridad implementados

- **Higiene del repositorio (`.gitignore`)**: exclusión de archivos locales de IDE (`.idea/`, `*.iml`, `.vscode/`), credenciales y variables de entorno (`.env`, `*.pem`, `*.key`, `*.jks`, `*.p12`), artefactos de compilación (`build/`, `out/`, `target/`, `*.class`, `*.jar`), `node_modules/`, `.vercel` y datos generados en ejecución (`config`, `savedgames/`).
- **Validación de archivos (Java y Web)**:
  - Protección frente a *path traversal* al cargar o eliminar partidas en `src/Joc.java`.
  - Límite máximo de tamaño de **64 KB** al leer configuración o partidas guardadas tanto en `src/Joc.java` como al importar `.txt` en `web/app.js`.
  - Validación estricta de dimensiones (`3`–`10`), símbolos (`X`, `O`, `-`), balance de fichas y modos de juego.
  - Sanitización del nombre de archivo al importar `.txt` en la versión web.
- **Seguridad del cliente web y cabeceras HTTP (`vercel.json`)**:
  - `Content-Security-Policy` restrictiva (`script-src 'self'`, `object-src 'none'`, `frame-ancestors 'none'`, `base-uri 'self'`, `form-action 'self'`, `upgrade-insecure-requests`).
  - `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: strict-origin-when-cross-origin`, `Permissions-Policy: camera=(), microphone=(), geolocation=()` y `Cross-Origin-Opener-Policy: same-origin`.
  - Sin uso de `innerHTML` ni `eval` (limpieza de DOM mediante `replaceChildren()`).
  - Cero dependencias de terceros en producción.
- **CI con mínimo privilegio (`.github/workflows/ci.yml`)**: `permissions: { contents: read }`, compilación estricta Java (`-Xlint:all -Werror`) y ejecución automática de las suites de tests Java y JavaScript en cada `push` y `pull_request` a `main`.
- **Protección en GitHub**: `secret_scanning` y `secret_scanning_push_protection` habilitados.
