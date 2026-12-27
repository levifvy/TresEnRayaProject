# Tres en Ratlla (TresEnRayaProject)

[![CI](https://github.com/levifvy/TresEnRayaProject/actions/workflows/ci.yml/badge.svg)](https://github.com/levifvy/TresEnRayaProject/actions/workflows/ci.yml)
[![Deploy: Vercel](https://img.shields.io/badge/Deploy-Vercel-000000?logo=vercel&logoColor=white)](https://tres-en-raya-project.vercel.app)

> [!TIP]
> **Jugar en vivo (Deploy en Vercel):** [https://tres-en-raya-project.vercel.app](https://tres-en-raya-project.vercel.app)

Juego de **Tres en Ratlla** (Tic-Tac-Toe) disponible tanto en **versión web responsiva** (desplegada gratis en Vercel, con selector `CA | ES`) como en **aplicación de consola Java 21 (TUI)** (interfaz en catalán). Ambas versiones comparten tableros configurables de `3x3` a `10x10`, 2 jugadores locales o IA (fácil y difícil con Minimax imbatible en `3x3`) y son interoperables mediante archivos de guardado `.txt`.

## Arquitectura

El proyecto sigue una arquitectura separada de tipo **MVC / Arquitectura TUI** dentro de `src/` (paquete por defecto, compatible con IntelliJ IDEA y compilación directa con `javac`; los archivos locales del IDE como `.idea/` y `*.iml` están excluidos en `.gitignore`):

- **`src/Joc.java`** (Modelo): lógica del tablero, validación de jugadas, detección de línea ganadora (`3` en raya en cualquier dirección en `O(1)`), detección de empate, marcador de sesión, IA (`PVC_FACIL` y `PVC_DIFICIL` con Minimax + poda Alfa-Beta en `3x3` y heurística en tableros `4x4`–`10x10`) y persistencia segura con `java.nio.file` en UTF-8. No accede a consola.
- **`src/TUI.java`** (Vista): renderizado ASCII alineado con índices de fila/columna, resaltado de la línea ganadora (`*X*` / `*O*`), menús interactivos y lectura segura basada en `nextLine()` con manejo de errores y EOF.
- **`src/Main.java`** (Controlador): flujo principal del programa, gestión de partidas guardadas, configuración persistente, revanchas y manejo de errores propagados por el modelo.
- **`src/ModeJoc.java`**: modos de juego (`PVP`, `PVC_FACIL`, `PVC_DIFICIL`).
- **`src/ResultatJugada.java`**: códigos de resultado al ejecutar una jugada (`OK`, `FORA_DE_RANG`, `CASELLA_OCUPADA`, `PARTIDA_NO_INICIADA`, `PARTIDA_ACABADA`).
- **`test/`**: suite de tests unitarios y de integración en Java puro (sin dependencias externas).

## Requisitos

- **JDK 21** o superior.

## Compilación, ejecución y tests

Desde la raíz del proyecto:

### Compilar
```bash
mkdir -p build/classes build/test-classes
javac -Xlint:all -Werror -d build/classes src/*.java
javac -Xlint:all -Werror -cp build/classes -d build/test-classes test/*.java
```

### Ejecutar el juego
```bash
java -cp build/classes Main
```

### Ejecutar la suite de tests
```bash
java -ea -cp build/classes:build/test-classes TestRunner
```

> En Windows, sustituye `:` por `;` en `-cp`.

## Modos de juego

1. **2 Jugadors (Humà vs Humà)** (`PVP`): turnos alternos entre Jugador 1 (`X`) y Jugador 2 (`O`).
2. **1 Jugador vs IA (Fàcil)** (`PVC_FACIL`): la máquina (`O`) elige casillas vacías aleatorias.
3. **1 Jugador vs IA (Difícil)** (`PVC_DIFICIL`):
   - En tableros `3x3`: **Minimax con poda Alfa-Beta** exacto (imbatible).
   - En tableros `4x4` a `10x10`: búsqueda de victoria/bloqueo inmediato más heurística de amenazas, horquillas y control del centro.

## Controles durante la partida

- **Coordenadas**: introduce primero la fila y después la columna en el rango `0` a `mida - 1`.
- **`-1`** (en fila o columna): guarda la partida actual y vuelve al menú principal.
- **`-2`** (en fila o columna): abandona la partida sin guardar y vuelve al menú principal.

## Persistencia y formatos

### Configuración (`config`)
Formato actual (UTF-8):
```text
mida=3
mode=PVP
```
También mantiene compatibilidad de lectura con el formato antiguo que contenía únicamente un número entero (por ejemplo, `5`).

### Partidas guardadas (`savedgames/*.txt`)
Formato actual (UTF-8):
```text
<torn>
<fila 0 separada por espacios>
...
<fila N-1 separada por espacios>
MODE:<PVP|PVC_FACIL|PVC_DIFICIL>
```
Características:
- Nombres únicos con marca temporal `yyyyMMdd_HHmmss.txt` (y sufijo `_1`, `_2`, ... si hay colisión en el mismo segundo).
- Compatibilidad de lectura con partidas antiguas sin línea `MODE:`, con espacios finales o con turno `1`/`2`.
- Validación estricta de contenido (dimensiones, símbolos y balance de fichas) y protección frente a *path traversal*.
- Desde el menú **2. Carregar / Gestionar partides** se puede cargar una partida, eliminar una concreta o eliminar todas.

## Versión Web y despliegue gratuito en Vercel

Además de la aplicación de consola Java 21, el proyecto incluye una **versión web estática** en `web/` (HTML5 + CSS Vanilla + JavaScript ES Modules, sin dependencias externas ni paso de compilación), lista para desplegarse gratis en **Vercel** (plan Hobby).

### Estructura de `web/`
- **`web/index.html`**: interfaz responsiva en **catalán** por defecto con selector instantáneo **`CA | ES`**.
- **`web/styles.css`**: diseño editorial limpio con tablero adaptable de `3x3` a `10x10`, coordenadas `0..N-1` y resaltado de línea ganadora.
- **`web/game.js`**: motor de juego puro (ES Module compatible con navegador y Node.js) con paridad funcional respecto a `src/Joc.java`, IA fácil y difícil (Minimax imbatible en `3x3` y heurística en `4x4`–`10x10`).
- **`web/app.js`**: integración con el DOM, `localStorage`, exportación e importación de partidas `.txt` 100% interoperables con la versión Java.
- **`web/favicon.svg`**: icono SVG del sitio.
- **`vercel.json`**: configura `outputDirectory: "web"`, `cleanUrls: true` y cabeceras de seguridad HTTP (`Content-Security-Policy`, `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`, `Permissions-Policy` y `Cross-Origin-Opener-Policy`).

### Probar la versión web en local
```bash
python3 -m http.server 8080 -d web
```
Abre `http://localhost:8080` en tu navegador.

### Ejecutar los tests de la versión web (Node.js 22+)
```bash
node --test test/web-game.test.mjs
```

### Despliegue en Vercel
- **URL de producción:** [https://tres-en-raya-project.vercel.app](https://tres-en-raya-project.vercel.app)

El despliegue estático utiliza `vercel.json` en la raíz del repositorio (`outputDirectory: "web"`). Con la cuenta gratuita de Vercel (plan Hobby):
```bash
npx vercel --prod
```
O conectando el repositorio de GitHub desde el panel de Vercel (detecta `vercel.json` automáticamente sin necesidad de `buildCommand`).

## Seguridad y CI

- Consulta [SECURITY.md](SECURITY.md) para ver los controles de seguridad implementados (validación de archivos, límite de 64 KB, cabeceras HTTP/CSP en `vercel.json`, `.gitignore` endurecido y política de reporte responsable).
- El workflow [`.github/workflows/ci.yml`](.github/workflows/ci.yml) compila y ejecuta automáticamente las suites de tests de Java y JavaScript con permisos mínimos (`contents: read`).
