<div align="center">

<img src="docs/img/logo.png" alt="Logo de Costo Stock" width="140">

# Costo Stock

### *Nada se pierde, todos ganamos*

**Marketplace móvil de excedentes de inventario con impacto ambiental medible**

Desarrollo de Aplicaciones Móviles · DSY1105 · Evaluación Parcial 4

</div>

---

## 1. Integrantes del equipo

| Integrante | Rol |
| --- | --- |
| **Gonzalo Calderón** | Desarrollador |
| **Pablo Romero** | Desarrollador |
| **Antonio de Juan** | Desarrollador |

📋 **Planificación del trabajo (Trello):** [tablero Costo Stock SpA](https://trello.com/b/iboh1BBz/costostock-spa)

---

## 2. El caso planteado

### Contexto

**Costo Stock SpA** es una PYME chilena que gestiona **excedentes de inventario (overstock)**: productos próximos a vencer o de término de temporada. Su modelo de negocio reintroduce esos productos al mercado mediante **georreferenciación** y principios de **economía circular**, para disminuir las pérdidas comerciales y el desperdicio.

Hoy opera con una plataforma web. La aplicación móvil busca **llegar a un público más joven** y **mostrar el impacto ambiental** de cada venta.

### Problemática

| Quién | Problema |
| --- | --- |
| **Comercios y proveedores** | Acumulan stock que no alcanzan a vender a tiempo: pierden dinero y producto. |
| **Compradores** | No se enteran de las ofertas cercanas ni del tiempo que les queda para aprovecharlas. |
| **La sociedad** | Los productos desechados generan emisiones que se podrían evitar. Pocas veces se ve ese impacto. |

### Objetivo

Construir una app móvil donde los proveedores **publiquen excedentes con descuento y tiempo limitado**, los compradores **los encuentren, los compren y los retiren**, y cada compra muestre **cuánto CO₂ se evitó**.

### Perfiles de usuario

| Perfil | Qué necesita |
| --- | --- |
| 🛒 **Comprador** | Explorar ofertas (incluso sin cuenta), ver cuáles están cerca, comprar, retirar con un voucher y ver su impacto. |
| 🏪 **Proveedor** | Publicar productos en liquidación, controlar su stock y ver sus ventas. |
| 🛡️ **Administrador** | Mantener la calidad de la plataforma aprobando proveedores y publicaciones. |

---

## 3. La solución propuesta

Una **aplicación Android** (Kotlin + Jetpack Compose) conectada a un **backend de dos microservicios Spring Boot con MySQL**, desplegado en **AWS EC2**. Los favoritos del comprador se guardan solo en su teléfono, y el precio de cada producto se muestra también en dólares gracias a una **API externa**.

### Funcionalidades

| Perfil | Funcionalidades |
| --- | --- |
| **Todos** | Catálogo público sin cuenta · búsqueda, filtro por categoría y orden por cercanía (GPS) · contador regresivo de cada oferta · indicadores del día (dólar, euro, UF) · editar perfil |
| **Comprador** | Compra con pago simulado · voucher con código único · **favoritos guardados en el teléfono** · historial de compras y total de **CO₂ evitado** |
| **Proveedor** | **Crear, editar y eliminar** productos · oferta con **fecha y hora de término** o producto a precio normal · foto con la cámara · ubicación de retiro con GPS · métricas de ventas |
| **Administrador** | Aprobar o rechazar proveedores y publicaciones |

### Recorrido por la aplicación

#### Acceso

<table>
<tr>
<td align="center" width="25%"><img src="docs/capturas/app/01-login.png" width="190"><br><b>Inicio de sesión</b><br><sub>Entrar, registrarse o seguir explorando sin cuenta</sub></td>
<td align="center" width="25%"><img src="docs/capturas/app/02-catalogo.png" width="190"><br><b>Catálogo público</b><br><sub>Filtros, indicadores del día y contador de cada oferta</sub></td>
<td align="center" width="25%"><img src="docs/capturas/app/03-detalle.png" width="190"><br><b>Detalle del producto</b><br><sub>Precio en pesos y en dólares, favorito y botón comprar</sub></td>
<td align="center" width="25%"><img src="docs/capturas/app/11-perfil.png" width="190"><br><b>Perfil</b><br><sub>Datos de la cuenta, edición y cierre de sesión</sub></td>
</tr>
</table>

#### Perfil comprador

<table>
<tr>
<td align="center" width="25%"><img src="docs/capturas/app/04-compra.png" width="190"><br><b>Compra</b><br><sub>Cantidad, pago simulado y total</sub></td>
<td align="center" width="25%"><img src="docs/capturas/app/05-voucher.png" width="190"><br><b>Voucher</b><br><sub>Código de retiro y CO₂ evitado</sub></td>
<td align="center" width="25%"><img src="docs/capturas/app/06-favoritos.png" width="190"><br><b>Favoritos</b><br><sub>Guardados localmente con Room</sub></td>
<td align="center" width="25%"><img src="docs/capturas/app/07-historial.png" width="190"><br><b>Historial</b><br><sub>Compras y total de CO₂ evitado</sub></td>
</tr>
</table>

#### Perfil proveedor y administrador

<table>
<tr>
<td align="center" width="33%"><img src="docs/capturas/app/08-mis-productos.png" width="190"><br><b>Mis productos</b><br><sub>Métricas, editar y eliminar</sub></td>
<td align="center" width="33%"><img src="docs/capturas/app/09-publicar.png" width="190"><br><b>Publicar</b><br><sub>Calendario y hora de término, foto y ubicación</sub></td>
<td align="center" width="33%"><img src="docs/capturas/app/10-moderacion.png" width="190"><br><b>Moderación</b><br><sub>Aprobar o rechazar proveedores y publicaciones</sub></td>
</tr>
</table>

---

## 4. Diagramas

### 4.1 Arquitectura general

```mermaid
flowchart LR
    subgraph TEL["Teléfono Android"]
        UI["Interfaz<br/>Jetpack Compose"] --> VM["ViewModels<br/>(MVVM)"]
        VM --> REPO["Repositorio"]
        REPO --> ROOM[("Room<br/>solo favoritos")]
    end

    REPO -->|"Retrofit 1 · HTTP :80 · JWT"| GW
    REPO -->|"Retrofit 2 · HTTPS"| EXT["mindicador.cl<br/>API externa"]

    subgraph AWS["AWS EC2 · Docker Compose"]
        GW["nginx<br/>gateway"] --> US["usuarios-service<br/>Spring Boot :8081"]
        GW --> OS["ofertas-service<br/>Spring Boot :8082"]
        OS -. "REST interno" .-> US
        US --> DB1[("MySQL<br/>usuarios_db")]
        OS --> DB2[("MySQL<br/>ofertas_db")]
    end
```

**Cómo leerlo:** la app habla con dos servicios distintos. Uno es nuestro backend, al que entra por un único punto (el gateway nginx) y con el token de sesión. El otro es una API pública que va por un cliente separado, que nunca recibe ese token. Cada microservicio tiene su propia base de datos.

### 4.2 Arquitectura de la app (MVVM)

```mermaid
flowchart LR
    P["Pantalla<br/>(Compose)"] -->|"eventos"| V["ViewModel"]
    V -->|"estado · StateFlow"| P
    V --> R["Repositorio<br/>única fuente de datos"]
    R --> A["Retrofit<br/>microservicios"]
    R --> X["Retrofit<br/>API externa"]
    R --> L["Room<br/>favoritos"]
```

La pantalla solo dibuja estado y avisa eventos. Las reglas y validaciones viven en los ViewModels y en el Repositorio, por eso se pueden probar sin interfaz.

### 4.3 Modelo de datos

```mermaid
erDiagram
    USUARIO ||--o{ OFERTA : publica
    USUARIO ||--o{ COMPRA : realiza
    OFERTA ||--o{ COMPRA : genera
    USUARIO ||--o{ FAVORITO : guarda
    OFERTA ||--o{ FAVORITO : "es marcada en"

    USUARIO {
        bigint id PK
        string nombre
        string correo UK
        string password_hash
        string rol
        string estado
    }
    OFERTA {
        bigint id PK
        bigint proveedor_id
        string titulo
        string categoria
        int precio_original
        int precio_oferta
        int stock
        double peso_kg
        long vigencia_millis
        boolean en_oferta
        string estado
    }
    COMPRA {
        bigint id PK
        bigint comprador_id
        bigint oferta_id
        int cantidad
        long total
        double co2_evitado
        string codigo_voucher UK
    }
    FAVORITO {
        bigint usuario_id PK
        bigint oferta_id PK
        string titulo
        int precio_oferta
    }
```

| Entidad | Dónde se guarda |
| --- | --- |
| `USUARIO` | MySQL `usuarios_db` (usuarios-service) |
| `OFERTA` y `COMPRA` | MySQL `ofertas_db` (ofertas-service) |
| `FAVORITO` | Room (SQLite) **solo en el teléfono** |

Los servicios se relacionan por `id`, no por clave foránea, porque cada uno tiene su propia base de datos.

### 4.4 Ciclo de vida de una publicación

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE: El proveedor publica
    PENDIENTE --> APROBADO: El administrador aprueba
    PENDIENTE --> RECHAZADO: El administrador rechaza
    APROBADO --> PENDIENTE: El proveedor edita
    APROBADO --> [*]: El proveedor elimina
```

Solo las publicaciones **aprobadas** aparecen en el catálogo y se pueden comprar. Cada edición vuelve a revisión.

### 4.5 Secuencia de una compra

```mermaid
sequenceDiagram
    actor U as Comprador
    participant A as App
    participant G as Gateway nginx
    participant O as ofertas-service
    participant D as MySQL ofertas_db

    U->>A: Confirma el pago (tarjeta ficticia)
    A->>A: Valida el formulario y simula el pago (900 ms)
    A->>G: POST /api/compras con token JWT
    G->>O: Reenvía la petición
    O->>D: UPDATE stock solo si stock mayor o igual a la cantidad
    alt Hay stock
        O->>D: INSERT de la compra con su código de voucher
        O-->>A: 201 con el id de la compra
        A-->>U: Muestra el voucher y el CO2 evitado
    else Stock agotado o oferta vencida
        O-->>A: 409 con el motivo
        A-->>U: Muestra el mensaje
    end
```

El descuento de stock y el registro de la compra ocurren en **una sola transacción**: si algo falla, no queda stock descontado sin compra.

---

## 5. Flujos de navegación

### 5.1 Mapa general de la app

```mermaid
flowchart TD
    A([Abrir la app]) --> P["Productos<br/>catálogo público"]
    P --> DT["Detalle del producto"]
    DT -->|"Comprar o corazón sin sesión"| LG["Login"]
    LG <-->|"¿No tienes cuenta?"| RG["Registro"]
    LG -->|"Rol comprador"| CP["Productos"]
    LG -->|"Rol proveedor"| MP["Mis productos"]
    LG -->|"Rol administrador"| MO["Moderación"]

    subgraph COMPRADOR["Comprador · barra: Productos, Favoritos, Historial, Perfil"]
        CP --> CD["Detalle"]
        CD --> CC["Compra"]
        CC --> CV["Voucher"]
        FV["Favoritos"] --> CD
        HI["Historial"] --> CV
    end

    subgraph PROVEEDOR["Proveedor · barra: Mis productos, Publicar, Perfil"]
        MP --> ED["Editar producto"]
        PB["Publicar"] --> MP
    end

    subgraph ADMIN["Administrador · barra: Moderación, Perfil"]
        MO
    end
```

### 5.2 Rutas de la aplicación

| Ruta | Pantalla | Quién |
| --- | --- | --- |
| `login`, `registro` | Inicio de sesión y registro | Todos |
| `ofertas` | Productos (catálogo) | Visitante y comprador |
| `detalle/{id}` | Detalle del producto | Visitante y comprador |
| `compra/{id}` | Pago simulado | Comprador |
| `voucher/{id}` | Comprobante de compra | Comprador |
| `favoritos` | Favoritos | Comprador |
| `historial` | Historial y CO₂ evitado | Comprador |
| `mis_ofertas` | Mis productos y métricas | Proveedor |
| `publicar`, `editar/{id}` | Publicar o editar un producto | Proveedor |
| `moderacion` | Aprobar proveedores y publicaciones | Administrador |
| `perfil` | Perfil, edición y cierre de sesión | Todos con sesión |

La barra de navegación inferior cambia según el rol. Al cerrar sesión, la app vuelve al catálogo público.

### 5.3 Flujo del visitante que decide comprar

```mermaid
flowchart LR
    A["Explora el catálogo<br/>sin cuenta"] --> B["Abre un producto"]
    B --> C["Toca Comprar"]
    C --> D["Login o Registro"]
    D --> E["Vuelve al producto<br/>automáticamente"]
    E --> F["Compra"]
    F --> G["Voucher"]
```

El producto que quería comprar se recuerda durante el login, así que no se pierde el contexto.

### 5.4 Flujo del proveedor

```mermaid
flowchart LR
    A["Se registra<br/>como proveedor"] --> B["Cuenta PENDIENTE"]
    B -->|"El administrador la aprueba"| C["Cuenta APROBADA"]
    C --> D["Publica un producto<br/>con fecha y hora"]
    D --> E["Publicación PENDIENTE"]
    E -->|"El administrador la aprueba"| F["Visible en el catálogo"]
    F --> G["Edita o elimina<br/>desde Mis productos"]
    G -->|"Al editar"| E
```

---

## 6. Tecnologías

| Capa | Tecnología |
| --- | --- |
| App | Kotlin, Jetpack Compose, Material 3, Navigation Compose, MVVM con StateFlow y corrutinas |
| Red | Retrofit + Gson + OkHttp (microservicios y API externa), Coil para las fotos |
| Datos locales | Room (favoritos) |
| Recursos nativos | Cámara, GPS (Google Play Services) |
| Backend | Spring Boot 3.3, Java 21, JWT, BCrypt |
| Base de datos | MySQL 8.4 (una base por servicio) |
| Infraestructura | Docker Compose, nginx, AWS EC2 |
| Calidad | JUnit 4, MockK, kotlinx-coroutines-test, JaCoCo |

---

## 7. Endpoints utilizados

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

**API externa** (consumida con Retrofit):

| Servicio | Endpoint | Uso en la app |
| --- | --- | --- |
| mindicador.cl (público, sin clave) | `GET https://mindicador.cl/api` | Dólar, euro y UF del día. Se muestran en el catálogo y se usan para el precio en dólares del detalle. |

Va en un cliente Retrofit propio (`data/remote/IndicadoresApi.kt`), separado del que habla con los microservicios, y con caché en memoria (`IndicadoresRepositorio`). Si la API no responde, la app funciona igual y simplemente no muestra ese dato.

---

## 8. Calidad: pruebas unitarias

**126 pruebas** con **JUnit 4 + MockK + kotlinx-coroutines-test**, todas en verde, sobre los ViewModels, el Repositorio y las utilidades.

| Paquete | Cobertura de instrucciones | Cobertura de ramas |
| --- | --- | --- |
| `viewmodel` | 98 % | 78 % |
| `data` | 94 % | 76 % |
| `util` | 100 % | 100 % |
| **Total (lógica)** | **97 %** | **84 %** |

<table>
<tr>
<td align="center" width="50%"><img src="docs/capturas/tests.png" width="420"><br><sub>126 pruebas ejecutadas con éxito</sub></td>
<td align="center" width="50%"><img src="docs/capturas/informe%20JaCoCo.png" width="420"><br><sub>Informe de cobertura (JaCoCo)</sub></td>
</tr>
</table>

| Archivo | Qué prueba |
| --- | --- |
| `data/RepositorioTest` | Repositorio con la API y el DAO de favoritos simulados: cuentas, lecturas, CRUD de ofertas, compra, moderación, favoritos y errores de red |
| `data/IndicadoresRepositorioTest` | API externa: caché, vencimiento de caché y fallos |
| `data/SessionManagerTest` | Sesión en memoria y borrado del token |
| `viewmodel/*Test` | Todos los ViewModels: login y registro, catálogo, detalle, compra y pago, historial, voucher, publicar y editar, moderación, favoritos, perfil e indicadores |
| `util/*Test`, `ReglasTest` | Validaciones, formatos, distancia (Haversine), CO₂ y conversión a dólares |

**Ejecutar:** en Android Studio, clic derecho sobre `app/src/test` → *Run Tests*, o por consola `.\gradlew.bat testDebugUnitTest` (Windows) o `./gradlew testDebugUnitTest`.

**Medir la cobertura:** tarea Gradle `jacocoReporteLogica`. El informe queda en `app/build/reports/jacoco/jacocoReporteLogica/html/index.html`. Mide la **lógica** (paquetes `viewmodel`, `data` y `util`) y excluye, a propósito, lo que no es lógica o necesita Android: clases que solo guardan datos, interfaz Retrofit y fábricas de red, código generado por Room, `AppDatabase`, `AppViewModelProvider`, `Ubicacion` (GPS) e `Imagenes` (Bitmap).

---

## 9. APK firmado

<table>
<tr>
<td align="center" width="50%"><img src="docs/capturas/apk-firmado.png" width="420"><br><sub>APK firmado en <code>release/CostoStock-release.apk</code></sub></td>
<td align="center" width="50%"><img src="docs/capturas/jks.png" width="420"><br><sub>Llave de firma en <code>keystore/costostock-release.jks</code></sub></td>
</tr>
</table>

- **Llave:** `keystore/costostock-release.jks` (alias `costostock`, RSA 2048, válida hasta 2054).
- **Configuración:** `keystore.properties` (raíz) y el bloque `signingConfigs` de `app/build.gradle.kts`.
- **Huella SHA-256 del certificado:** `36:17:6E:84:49:A3:7C:07:0B:31:27:2E:66:FC:59:E2:C0:68:7E:86:F5:FC:43:EA:91:CE:FA:B5:CD:76:6B:4D`
- **Generar el APK:** en Android Studio, *Build Variants* → variante **release** → *Build → Build Bundle(s) / APK(s) → Build APK(s)*. Queda en `app/build/outputs/apk/release/app-release.apk`; la copia entregada está en `release/CostoStock-release.apk`.
- **Verificar la firma:** `apksigner verify --print-certs release/CostoStock-release.apk` (viene en `Android/Sdk/build-tools/<versión>/`).

> La llave y sus contraseñas se dejan en el repositorio porque la evaluación lo exige. En una app real nunca se publican.

---

## 10. Cómo ejecutar el proyecto

1. **Backend:** ver [`backend/README.md`](backend/README.md). En local: `cd backend`, copiar `.env.example` a `.env` y `docker compose up -d --build`.
2. **Dirección del servidor:** en `gradle.properties` define `API_URL` con la IP o el dominio de tu servidor, con `/` final y sin puerto (ejemplo: `API_URL=http://3.15.20.30/`). Por defecto apunta a `http://10.0.2.2/`, que es tu PC visto desde el emulador.
3. **App:** abre el proyecto en Android Studio, sincroniza Gradle y ejecútalo en un emulador o dispositivo con Android 8.0 (API 26) o superior.

**Cuentas de demostración** (clave `demo123`):

| Perfil | Correo |
| --- | --- |
| Comprador | `comprador@demo.cl` |
| Proveedor | `proveedor@demo.cl` |
| Administrador | `admin@demo.cl` |

---

<div align="center">

**Costo Stock** · Gonzalo Calderón · Pablo Romero · Antonio de Juan

*DSY1105 · Desarrollo de Aplicaciones Móviles*

</div>
