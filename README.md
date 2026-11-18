# CostoStockapp
Costo Stock SpA es una PYME orientada a la gestión de excedentes de inventario (overstock). Su modelo de negocio reintroduce al mercado productos próximos a vencer o de término de temporada mediante georreferenciación y principios de economía circular, disminuyendo pérdidas comerciales y desperdicios.

## Arquitectura

| Parte | Tecnología | Qué guarda |
| --- | --- | --- |
| App Android (`app/`) | Kotlin, Jetpack Compose, MVVM, Retrofit | Interfaz y lógica de pantalla |
| Servidor (`server/`) | Node.js + Express + SQLite, en **AWS EC2** | Usuarios, ofertas, compras y fotos |
| Base local (Room) | SQLite en el teléfono | **Solo los favoritos** del comprador |

Guía para desplegar el servidor en EC2: [`server/README.md`](server/README.md).

## Funcionalidades
- Catálogo público sin cuenta; para comprar se pide iniciar sesión (y vuelve al producto).
- Compra simulada con voucher y CO₂ evitado.
- **Favoritos** (comprador): corazón en cada producto y pestaña «Favoritos», guardados localmente.
- Proveedor: publica ofertas eligiendo **fecha de término y hora** (calendario + horas, máx. 7 días) o productos a precio normal; foto con cámara y ubicación.
- Administrador: aprueba proveedores y publicaciones.

## Ejecutar
1. Servidor: ver `server/README.md` (local: `cd server && npm install && npm start`).
2. En `gradle.properties` define `API_URL` (IP o dominio de tu EC2, terminado en `/`). Por defecto apunta a `http://10.0.2.2:3000/` (tu PC desde el emulador).
3. Abre el proyecto en Android Studio, sincroniza Gradle y ejecuta en un emulador o dispositivo (Android 8.0 / API 26 o superior).

Cuentas de demostración (clave `demo123`): `comprador@demo.cl`, `proveedor@demo.cl`, `admin@demo.cl`.
