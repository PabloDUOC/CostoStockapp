# CostoStockapp
Costo Stock SpA es una PYME orientada a la gestión de excedentes de inventario (overstock). Su modelo de negocio reintroduce al mercado productos próximos a vencer o de término de temporada mediante georreferenciación y principios de economía circular, disminuyendo pérdidas comerciales y desperdicios.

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

## API externa (Retrofit)

| Servicio | Endpoint | Uso en la app |
| --- | --- | --- |
| mindicador.cl (público, sin clave) | `GET https://mindicador.cl/api` | Indicadores económicos de Chile: valor del dólar, euro y UF. Se muestran en el catálogo y se usan para el precio en dólares del detalle. |

Va en un cliente Retrofit propio (`data/remote/IndicadoresApi.kt`), separado del que habla con los microservicios, y con caché en memoria
(`IndicadoresRepositorio`). Si la API no responde, la app funciona igual y simplemente no muestra ese dato.

## Ejecutar
1. Backend: ver `backend/README.md` (local: `cd backend && cp .env.example .env && docker compose up -d --build`).
2. En `gradle.properties` define `API_URL` (IP o dominio de tu EC2, con `/` final y sin puerto). Por defecto apunta a `http://10.0.2.2/` (tu PC desde el emulador).
3. Abre el proyecto en Android Studio, sincroniza Gradle y ejecuta en un emulador o dispositivo (Android 8.0 / API 26 o superior).

Cuentas de demostración (clave `demo123`): `comprador@demo.cl`, `proveedor@demo.cl`, `admin@demo.cl`.
