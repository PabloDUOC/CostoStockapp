# CostoStockapp
Costo Stock SpA es una PYME orientada a la gestión de excedentes de inventario (overstock). Su modelo de negocio reintroduce al mercado productos próximos a vencer o de término de temporada mediante georreferenciación y principios de economía circular, disminuyendo pérdidas comerciales y desperdicios.

## Integrantes

| Nombre | Rol en el equipo |
| --- | --- |
| Pablo Romero | Desarrollador |
| Antonio De Juan | Desarrollador |
| Gonzalo Calderón | Desarrollador |

Asignatura DSY1105 · Evaluación Parcial 4 · Planificación: [https://trello.com/b/iboh1BBz/costostock-spa](https://trello.com/b/iboh1BBz/costostock-spa).

## Arquitectura

| Parte | Tecnología | Qué guarda |
| --- | --- | --- |
| App Android (`app/`) | Kotlin, Jetpack Compose, MVVM, Retrofit, Room | Interfaz y lógica de pantalla; **favoritos** en la base local |
| `backend/usuarios-service` | Spring Boot 3 + MySQL | Cuentas, sesión (JWT), moderación de proveedores |
| `backend/ofertas-service` | Spring Boot 3 + MySQL | Ofertas (CRUD), fotos, compras, voucher y CO₂ |
| Gateway | nginx + Docker Compose, en **AWS EC2** | Puerta de entrada única (puerto 80) |

Guía para levantar el backend en tu PC y en EC2: [`backend/README.md`](backend/README.md).

## Funcionalidades
- Catálogo público sin cuenta; para comprar se pide iniciar sesión (y vuelve al producto).
- Compra simulada con voucher y CO₂ evitado.
- **Favoritos** (comprador): corazón en cada producto y pestaña «Favoritos», guardados localmente.
- Proveedor: publica ofertas eligiendo **fecha de término y hora**, o productos a precio normal; foto con cámara y ubicación. Puede **editar** y **eliminar** sus productos.
- Todos: **editar perfil** (nombre y contraseña).
- Administrador: aprueba proveedores y publicaciones.
- **API externa** (mindicador.cl): dólar, euro y UF del día en el catálogo, y el precio de cada producto en dólares en su detalle.

## Endpoints utilizados

**Microservicios propios** (Spring Boot, vía gateway nginx; detalle completo en [`backend/README.md`](backend/README.md)):

| Método | Ruta | Descripción |
| --- | --- | --- |
| POST | `/api/auth/registro`, `/api/auth/login` | Crear cuenta e iniciar sesión (JWT) |
| GET / PUT | `/api/usuarios/me` | Ver y **editar** el perfil |
| GET / POST | `/api/admin/proveedores-pendientes`, `/api/admin/proveedores/{id}/resolver` | Moderación de proveedores |
| GET | `/api/ofertas`, `/api/ofertas/{id}` | Catálogo público y detalle |
| POST / PUT / DELETE | `/api/ofertas`, `/api/ofertas/{id}` | **Crear, editar y eliminar** ofertas (proveedor) |
| GET | `/api/mis-ofertas`, `/api/mis-metricas` | Ofertas y ventas del proveedor |
| GET / POST | `/api/admin/ofertas-pendientes`, `/api/admin/ofertas/{id}/resolver` | Moderación de publicaciones |
| POST / GET | `/api/compras`, `/api/compras/{id}`, `/api/compras/co2-total` | Comprar, historial, voucher y CO₂ |

**API externa** (consumida con Retrofit): `GET https://mindicador.cl/api` (ver sección siguiente).

## API externa (Retrofit)

| Servicio | Endpoint | Uso en la app |
| --- | --- | --- |
| mindicador.cl (público, sin clave) | `GET https://mindicador.cl/api` | Indicadores económicos de Chile: valor del dólar, euro y UF. Se muestran en el catálogo y se usan para el precio en dólares del detalle. |

Va en un cliente Retrofit propio (`data/remote/IndicadoresApi.kt`), separado del que habla con los microservicios, y con caché en memoria
(`IndicadoresRepositorio`). Si la API no responde, la app funciona igual y simplemente no muestra ese dato.

## Pruebas unitarias

126 pruebas con **JUnit 4 + MockK + kotlinx-coroutines-test** en `app/src/test`:

| Archivo | Qué prueba |
| --- | --- |
| `data/RepositorioTest` | Repositorio con la API (Retrofit) y el DAO de favoritos simulados: cuentas, lecturas, CRUD de ofertas, compra, moderación, favoritos y manejo de errores de red |
| `data/IndicadoresRepositorioTest` | API externa: caché, vencimiento de caché y fallos |
| `data/SessionManagerTest` | Sesión en memoria y borrado del token |
| `viewmodel/*Test` | Todos los ViewModels: login/registro, catálogo (filtros, orden por cercanía, favoritos), detalle, compra y pago, historial, voucher, publicar/editar (validación, fecha y hora, foto), moderación, favoritos, perfil e indicadores |
| `util/ValidadoresTest`, `util/FormatosTest`, `ReglasTest` | Validaciones, formatos, distancia (Haversine), CO₂ y conversión a dólares |

**Ejecutar:** en Android Studio, clic derecho sobre `app/src/test` → *Run Tests* (o *Run Tests with Coverage*), o por consola
`./gradlew testDebugUnitTest`.

**Cobertura (JaCoCo):** `./gradlew jacocoReporteLogica` genera el informe en
`app/build/reports/jacoco/jacocoReporteLogica/html/index.html`. Mide la **lógica** (paquetes `viewmodel`, `data` y `util`) y excluye,
a propósito, lo que no es lógica o necesita Android: clases que solo guardan datos, interfaz Retrofit y fábricas de red,
código generado por Room, `AppDatabase`, `AppViewModelProvider`, `Ubicacion` (GPS) e `Imagenes` (Bitmap).
Cobertura de la lógica (JaCoCo): 97 % de instrucciones, 84 % de ramas(if/else). 126 pruebas, todas en verde.

## APK firmado

- Llave: `keystore/costostock-release.jks` (alias `costostock`, RSA 2048, válida hasta 2054).
- Configuración: `keystore.properties` (raíz) + bloque `signingConfigs` en `app/build.gradle.kts`.
- Huella SHA-256 del certificado: `36:17:6E:84:49:A3:7C:07:0B:31:27:2E:66:FC:59:E2:C0:68:7E:86:F5:FC:43:EA:91:CE:FA:B5:CD:76:6B:4D`.
- Para generar el APK: en Android Studio abre **Build Variants** (barra lateral izquierda), elige la variante **release** y ve a
  **Build → Build Bundle(s) / APK(s) → Build APK(s)**. Queda en `app/build/outputs/apk/release/app-release.apk`.
  Cópialo a `release/CostoStock-release.apk` y súbelo al repositorio.
- Verificar la firma: `apksigner verify --print-certs release/CostoStock-release.apk` (viene en `Android/Sdk/build-tools/<versión>/`).
- Capturas del APK y del `.jks`: carpeta `docs/capturas/`.

> La llave y sus contraseñas se dejan en el repositorio porque la evaluación lo exige. En una app real nunca se publican.

## Ejecutar
1. Backend: ver `backend/README.md` (local: `cd backend && cp .env.example .env && docker compose up -d --build`).
2. En `gradle.properties` define `API_URL` (IP o dominio de tu EC2, con `/` final y sin puerto). Por defecto apunta a `http://10.0.2.2/` (tu PC desde el emulador).
3. Abre el proyecto en Android Studio, sincroniza Gradle y ejecuta en un emulador o dispositivo (Android 8.0 / API 26 o superior).

Cuentas de demostración (clave `demo123`): `comprador@demo.cl`, `proveedor@demo.cl`, `admin@demo.cl`.
