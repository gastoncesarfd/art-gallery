# Galería de Arte — Android + API REST + SQLite

Proyecto de ejemplo en tres capas: una **app Android** (Kotlin + Jetpack Compose) que muestra 50 obras clásicas de la pintura, un **backend REST** (Node.js + Express) y una **base de datos relacional** liviana (SQLite).

![CI backend](https://github.com/gastoncesarfd/art-gallery/actions/workflows/backend-ci.yml/badge.svg)
![CI android](https://github.com/gastoncesarfd/art-gallery/actions/workflows/android-ci.yml/badge.svg)

## Tabla de contenidos
1. [Especificación funcional](#1-especificación-funcional)
2. [Arquitectura y estructura](#2-arquitectura-y-estructura)
3. [Cómo correrlo](#3-cómo-correrlo)
4. [API REST](#4-api-rest)
5. [Base de datos](#5-base-de-datos)
6. [App Android](#6-app-android)
7. [Tests y cobertura](#7-tests-y-cobertura)
8. [CI/CD](#8-cicd)
9. [Flujo de ramas (Git Flow)](#9-flujo-de-ramas-git-flow)
10. [Decisiones y limitaciones](#10-decisiones-y-limitaciones)

---

## 1. Especificación funcional

| Pantalla | Comportamiento |
|----------|----------------|
| **Login** | Usuario y contraseña. Se valida contra la API (`test` / `test`). Si las credenciales son incorrectas se muestra el error y no se puede ingresar. |
| **Principal** (post login) | Arriba, un **carrusel** con las primeras 5 obras (avance automático cada 4 s). Debajo, el **listado** de las 50 obras en *cards* (imagen, título, autor y detalle mínimo: año · técnica · medidas, p. ej. «Óleo sobre lienzo · 73,7 × 92,1 cm»). **Paginado on demand**: se piden 10 obras por vez y se cargan más al hacer scroll hacia abajo (Paging 3). |
| **Detalle** | Al tocar una card: imagen grande, título, autor, año, técnica, medidas, museo y una **descripción de 100 a 200 caracteres**. |

Reglas de negocio:
- Solo existe el usuario `test` con contraseña `test` (se guarda hasheada con scrypt).
- Los endpoints de obras requieren token (Bearer). Con un token vencido (1 h) la app vuelve al login.
- Las 50 obras y sus datos están en [`docs/ARTWORKS.md`](docs/ARTWORKS.md).

## 2. Arquitectura y estructura

```
┌──────────────┐  HTTP/JSON   ┌───────────────────┐   SQL    ┌──────────┐
│ App Android  │ ───────────► │ API REST (Express)│ ───────► │  SQLite  │
│ Compose+MVVM │ ◄─────────── │  Node.js 22       │ ◄─────── │ (archivo)│
└──────┬───────┘              └───────────────────┘          └──────────┘
       │ imágenes (Coil)
       ▼
  Wikimedia Commons
```

```
art-gallery/
├── backend/                  API REST + base de datos
│   ├── src/                  app.js (rutas), auth.js, db.js, server.js, seed.js, data/artworks.js
│   ├── db/schema.sql         esquema relacional
│   └── test/                 unit/integration tests (node:test)
├── android/                  app Android (Gradle Kotlin DSL)
│   └── app/src/{main,test,debug}
├── docs/ARTWORKS.md          listado de las 50 obras
└── .github/workflows/        CI: backend-ci.yml, android-ci.yml
```

## 3. Cómo correrlo

### Backend (requiere Node.js ≥ 22.13)
```bash
cd backend
npm install
npm start            # http://localhost:3000  (crea y siembra db/gallery.sqlite la primera vez)
npm test             # tests
npm run test:coverage
```
Variables de entorno: `PORT` (3000), `DB_FILE` (`db/gallery.sqlite`), `JWT_SECRET` (si falta se genera uno aleatorio y los tokens se invalidan al reiniciar).

Prueba rápida:
```bash
TOKEN=$(curl -s -X POST localhost:3000/api/v1/auth/login \
  -H 'Content-Type: application/json' -d '{"username":"test","password":"test"}' | jq -r .token)
curl -s "localhost:3000/api/v1/artworks?page=1&pageSize=2" -H "Authorization: Bearer $TOKEN"
```

### Android (Android Studio Ladybug+ / JDK 17)
1. Levantá el backend (arriba).
2. Abrí la carpeta `android/` en Android Studio y ejecutá la app en un emulador.
   El emulador alcanza tu PC en `10.0.2.2`, que es la URL por defecto (`http://10.0.2.2:3000/`).
3. Celular físico (misma WiFi): `./gradlew installDebug -PapiBaseUrl=http://<IP-de-tu-PC>:3000/`

El HTTP en claro solo está habilitado en el build **debug** (`src/debug/`); el release exige HTTPS.

## 4. API REST

Base: `http://localhost:3000` · Prefijo: `/api/v1` · Formato: JSON · Auth: `Authorization: Bearer <token>`.

Formato de error uniforme: `{ "error": { "code": "…", "message": "…" } }`.

### `POST /api/v1/auth/login`
Request:
```json
{ "username": "test", "password": "test" }
```
Respuestas:
| Código | Cuándo | Body |
|--------|--------|------|
| 200 | Credenciales válidas | `{ "token": "<jwt>", "tokenType": "Bearer", "expiresIn": 3600, "user": { "id": 1, "username": "test" } }` |
| 400 | Falta `username`/`password` o no son texto (`INVALID_REQUEST`), o JSON mal formado (`INVALID_JSON`) | error |
| 401 | Usuario/contraseña incorrectos (`INVALID_CREDENTIALS`) | error |

### `GET /api/v1/artworks?page=1&pageSize=10`  🔒
Listado paginado (orden por `id`).

| Parámetro | Default | Regla |
|-----------|---------|-------|
| `page` | 1 | entero ≥ 1 |
| `pageSize` | 10 | entero entre 1 y 50 |

200:
```json
{
  "page": 1, "pageSize": 10, "totalItems": 50, "totalPages": 5, "hasNext": true,
  "items": [
    {
      "id": 1,
      "title": "La Gioconda (Mona Lisa)",
      "author": "Leonardo da Vinci",
      "year": "1503–1519",
      "technique": "Óleo sobre tabla de álamo",
      "dimensions": "77 × 53 cm",
      "imageUrl": "https://commons.wikimedia.org/wiki/Special:FilePath/Mona_Lisa,_by_Leonardo_da_Vinci,_from_C2RMF_retouched.jpg?width=800"
    }
  ]
}
```
Errores: 400 `INVALID_PAGINATION`, 401 `UNAUTHORIZED` (token ausente, inválido o vencido). Una página fuera de rango devuelve `items: []`.

### `GET /api/v1/artworks/{id}`  🔒
200:
```json
{
  "id": 2, "title": "La noche estrellada", "author": "Vincent van Gogh", "year": "1889",
  "technique": "Óleo sobre lienzo", "dimensions": "73,7 × 92,1 cm", "museum": "MoMA, Nueva York",
  "description": "Cielo nocturno turbulento sobre un pueblo dormido… (100–200 caracteres)",
  "imageUrl": "https://commons.wikimedia.org/wiki/Special:FilePath/Van_Gogh_-_Starry_Night_-_Google_Art_Project.jpg?width=1280"
}
```
Errores: 400 `INVALID_ID`, 401 `UNAUTHORIZED`, 404 `NOT_FOUND`.

### `GET /health`
Sin auth. `200 { "status": "ok" }`.

> Las imágenes se piden a Wikimedia Commons con un ancho (`width=800` en listado, `1280` en detalle) para no descargar archivos enormes.

## 5. Base de datos

SQLite (archivo `backend/db/gallery.sqlite`, creado al iniciar). Se usa el módulo `node:sqlite` incluido en Node, sin dependencias nativas. El esquema completo está en [`backend/db/schema.sql`](backend/db/schema.sql); el seed (usuario + 50 obras) se aplica solo si las tablas están vacías.

```mermaid
erDiagram
    users {
        INTEGER id PK
        TEXT username UK
        TEXT password_hash "scrypt salt:hash"
        TEXT created_at
    }
    artworks {
        INTEGER id PK
        TEXT title
        TEXT author "indexado"
        TEXT year "texto: fechas aproximadas"
        TEXT technique
        TEXT dimensions "alto × ancho, cm"
        TEXT museum
        TEXT description "CHECK 100..200 caracteres"
        TEXT image_file "archivo en Wikimedia Commons"
    }
```
Las dos tablas son independientes (el usuario solo se usa para autenticar).

Para pasar a una base de servidor (PostgreSQL/MySQL) alcanza con reemplazar `src/db.js` y las consultas de `src/app.js`; el esquema es SQL estándar.

## 6. App Android

- **Lenguaje/UI:** Kotlin, Jetpack Compose + Material 3. `minSdk 26`, `targetSdk 35`.
- **Arquitectura:** MVVM con repositorios; inyección manual (`AppContainer`).
- **Red:** Retrofit + kotlinx.serialization + OkHttp (interceptor que agrega el Bearer token).
- **Paginado:** Paging 3 (`ArtworkPagingSource`, 10 obras por página).
- **Imágenes:** Coil, con `User-Agent` propio (Wikimedia lo exige).
- **Navegación:** Navigation Compose (`login → home → detail/{id}`).

```
data/model        DTOs
data/remote       ArtApi (Retrofit), SessionManager, AuthInterceptor
data/paging       ArtworkPagingSource
data/repository   AuthRepository, ArtworkRepository
ui/login|home|detail   Screen + ViewModel
ui/navigation     AppNavigation
```

## 7. Tests y cobertura

| Capa | Herramienta | Qué se prueba |
|------|-------------|---------------|
| Backend | `node:test` + cobertura nativa de Node | Hash/JWT, seed y esquema, login, auth, paginado, detalle, errores (33 tests, ~99 % de líneas) |
| Android | JUnit4 + coroutines-test + MockWebServer + Kover | PagingSource, repositorios, ViewModels, capa HTTP completa (Retrofit + serialización + interceptor) |

```bash
cd backend && npm run test:coverage        # reporte en consola + coverage/lcov.info
cd android && ./gradlew testDebugUnitTest koverXmlReportDebug
```
En Android la cobertura excluye las funciones `@Composable`, el tema, `MainActivity` y `Application` (UI declarativa: se valida con tests instrumentados o manualmente).

## 8. CI/CD

Dos workflows de **GitHub Actions** (`.github/workflows/`), que corren en cada **pull request** hacia `development` o `master` (y en cada push a esas ramas), solo si cambió la parte correspondiente:

| Workflow | Pasos | Resultado visible en el PR |
|----------|-------|----------------------------|
| `backend-ci.yml` | Node 22 → `npm ci` → tests con cobertura | Check de estado + **comentario con la cobertura** (falla bajo 80 %) |
| `android-ci.yml` | JDK 17 + Android SDK → `testDebugUnitTest` + `koverXmlReportDebug` → `assembleDebug` | Check de estado + **comentario con la cobertura** (falla bajo 60 %) + APK debug como artefacto |

> Los comentarios del PR se publican solo en PRs del mismo repositorio (en forks el token es de solo lectura).

### ¿Hay algo gratuito?
Sí. Opciones para este proyecto:

| Opción | Plan gratuito | Comentario |
|--------|---------------|------------|
| **GitHub Actions** (recomendada) | Gratis e ilimitado en repos **públicos**; 2.000 min/mes en repos privados con cuenta Free | Ya integrada con PRs, checks y branch protection. Es la que usa este repo. |
| Codemagic | 500 min/mes en macOS M2 (cuenta personal) | Pensada para mobile; útil si después necesitás build de iOS o firmar/publicar en stores. |
| Bitrise | Plan Hobby gratuito, un usuario, créditos limitados | Muy orientada a mobile; los créditos alcanzan para pocos builds al mes. |
| CircleCI | Plan gratuito con créditos mensuales | Buena alternativa general, requiere más configuración. |

(Los límites cambian; verificá las condiciones vigentes en cada sitio. Fuentes: documentación de GitHub Actions y de Codemagic.)

**CD (deploy) sugerido para más adelante:** desplegar el backend en un PaaS con plan gratuito o muy barato (Render, Fly.io, Railway) disparado desde Actions al hacer merge a `master`; para la app, subir el AAB firmado a Google Play (pista interna) con la acción `r0adkll/upload-google-play` o Fastlane. Hoy el repo solo hace **CI**.

### Branch protection (recomendado)
Una vez que los workflows corrieron al menos una vez, en *Settings → Branches* protegé `master` y `development`: exigir pull request, exigir los checks `Unit tests + coverage` (backend) y `Unit tests + coverage + build` (Android) y bloquear force-push. Por línea de comandos:
```bash
gh api -X PUT repos/gastoncesarfd/art-gallery/branches/development/protection --input - <<'JSON'
{ "required_status_checks": { "strict": true, "contexts": ["Unit tests + coverage", "Unit tests + coverage + build"] },
  "enforce_admins": false,
  "required_pull_request_reviews": { "required_approving_review_count": 0 },
  "restrictions": null }
JSON
```
(Repetir para `master`.) Atención: como los workflows filtran por rutas, un PR que solo toque docs no ejecuta los checks; si los marcás como obligatorios, quitá los filtros `paths` de los workflows.

## 9. Flujo de ramas (Git Flow)

| Rama | Rol |
|------|-----|
| `master` | Código estable / lo que está en producción. Solo recibe merges desde `release/*` y `hotfix/*`. Cada merge se etiqueta (`v1.0.0`). |
| `development` | Integración: acá se juntan las features terminadas. Es la base de las ramas de trabajo. |
| `feature/<nombre>` | Una funcionalidad. Nace de `development` y vuelve a `development` por PR. |
| `release/<versión>` | Estabilización previa a publicar. Nace de `development`; se mergea a `master` y a `development`. |
| `hotfix/<nombre>` | Arreglo urgente sobre producción. Nace de `master`; se mergea a `master` y a `development`. |

```bash
git switch development && git switch -c feature/buscador
# … commits …  →  PR hacia development (corre el CI y comenta la cobertura)
git switch development && git switch -c release/1.1.0   # estabilizar
# PR release/1.1.0 → master, luego: git tag v1.1.0 y merge de vuelta a development
```

## 10. Decisiones y limitaciones

- **Backend en Node y no en Spring/Kotlin:** corre con una sola dependencia (Express) y la base va incluida en Node. Cambiar de stack no afecta a la app: el contrato es la API de la sección 4.
- **Login de demostración:** un único usuario fijo y un JWT propio (HS256, 1 h). Para producción: gestión de usuarios, refresh tokens, rate limiting y HTTPS.
- **Sesión en memoria:** la app no persiste el token; al cerrarla hay que volver a iniciar sesión.
- **Imágenes externas:** dependen de Wikimedia Commons (hotlink con `Special:FilePath`). Son reproducciones de obras de dominio público alojadas en Commons; para producción conviene alojar copias propias o un CDN.
- **El carrusel** reutiliza las primeras 5 obras del listado (no hay endpoint aparte).
- **Tests de UI (Compose) no incluidos:** la cobertura mide la lógica; los composables quedan fuera.
