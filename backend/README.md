# Backend de Costo Stock (Spring Boot + MySQL)

Dos microservicios en **Spring Boot 3 (Java 21)** con **MySQL 8**, detrás de un gateway **nginx**, todo con Docker Compose.
La app Android los consume con Retrofit. Los **favoritos** no pasan por el backend: viven solo en el teléfono (Room).

```
                              ┌──────────────────────────────┐
App Android ──HTTP :80──▶ nginx (gateway) ──▶ usuarios-service :8081 ──▶ MySQL: usuarios_db
 (Retrofit)                   │            └─▶ ofertas-service  :8082 ──▶ MySQL: ofertas_db  (+ fotos /uploads)
                              └── /internal/* NO se publica: solo ofertas-service → usuarios-service
```

| Microservicio | Responsabilidad | Base de datos |
| --- | --- | --- |
| `usuarios-service` (8081) | Registro, login (JWT), perfil, moderación de proveedores | `usuarios_db` |
| `ofertas-service` (8082) | Catálogo, CRUD de ofertas, fotos, compras con voucher, CO₂, métricas, moderación de ofertas | `ofertas_db` |

Cada servicio tiene **su propia base de datos** (usuario y esquema distintos). `ofertas-service` guarda solo el `id` del
proveedor/comprador y le pregunta a `usuarios-service` (REST interno) si un proveedor está aprobado y cuál es su nombre.
Las compras están junto a las ofertas porque descontar el stock y registrar la compra debe ser **una sola transacción**.

## Endpoints (los que usa la app)

| Método | Ruta | Acceso | Servicio |
| --- | --- | --- | --- |
| POST | `/api/auth/registro`, `/api/auth/login` | Público | usuarios |
| GET / **PUT** | `/api/usuarios/me` | Sesión | usuarios |
| GET | `/api/admin/proveedores-pendientes` | Admin | usuarios |
| POST | `/api/admin/proveedores/{id}/resolver` | Admin | usuarios |
| GET | `/api/ofertas`, `/api/ofertas?ids=1,2`, `/api/ofertas/{id}` | Público | ofertas |
| POST | `/api/ofertas` | Proveedor aprobado | ofertas |
| **PUT** | `/api/ofertas/{id}` | Dueño | ofertas |
| **DELETE** | `/api/ofertas/{id}` | Dueño o admin | ofertas |
| GET | `/api/mis-ofertas`, `/api/mis-metricas` | Proveedor | ofertas |
| GET / POST | `/api/admin/ofertas-pendientes`, `/api/admin/ofertas/{id}/resolver` | Admin | ofertas |
| POST / GET | `/api/compras`, `/api/compras/{id}`, `/api/compras/co2-total` | Comprador | ofertas |
| GET | `/api/salud`, `/api/usuarios/salud`, `/api/ofertas/salud` | Público | gateway / usuarios / ofertas |

**CRUD completo** desde la app: crear (publicar), leer (catálogo, historial), editar (oferta y perfil) y eliminar (oferta).
Errores con formato `{"mensaje": "...", "codigo": "..."}`. Contraseñas con BCrypt; sesión con JWT compartido entre servicios.

## 1. Probar en tu PC (opcional)

Necesitas Docker Desktop.

```bash
cd backend
cp .env.example .env        # Windows (PowerShell): Copy-Item .env.example .env
# edita .env con tus valores (ver comentarios dentro)
docker compose up -d --build
```

La primera vez tarda varios minutos (descarga imágenes y compila). Luego abre `http://localhost/api/salud` y
`http://localhost/api/ofertas` (debe mostrar 8 productos). El emulador de Android ve tu PC en `http://10.0.2.2/`
(es el valor por defecto de `API_URL`).

## 2. Crear la instancia en AWS EC2

**EC2 → Launch instance** y elige:

| Opción | Valor |
| --- | --- |
| Name | `costostock` |
| AMI | Ubuntu Server 24.04 LTS |
| Instance type | **t3.small** (2 GiB de RAM). Con t3.micro (1 GiB) MySQL + 2 JVM no caben bien |
| Key pair | RSA, formato `.pem` (guárdalo bien) |
| Auto-assign public IP | Enable |
| Storage | 20 GiB gp3 |
| Security group (entrada) | SSH 22 desde **My IP** · HTTP 80 desde **Anywhere (0.0.0.0/0)**. **No** abras 3306, 8081 ni 8082 |

Después asóciale una **Elastic IP** (EC2 → Elastic IPs → Allocate → Associate) para que la IP no cambie.

## 3. Instalar y arrancar (Ubuntu)

Desde tu PC (PowerShell, en la carpeta del proyecto; ajusta rutas e IP):

```powershell
scp -i C:\ruta\costostock.pem -r .\backend ubuntu@TU_IP:~/backend
ssh -i C:\ruta\costostock.pem ubuntu@TU_IP
```

Dentro de la instancia:

```bash
# Docker
sudo apt-get update
sudo apt-get install -y docker.io docker-compose-v2
sudo usermod -aG docker ubuntu
exit        # y vuelve a entrar por SSH para que aplique el grupo

# Memoria extra (swap de 2 GB): evita que compilar se quede sin RAM
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab

# Configuración
cd ~/backend
cp .env.example .env
nano .env       # cambia TODAS las contraseñas y claves (los comandos openssl están en el archivo)

# Construir y arrancar (la primera vez tarda 5-10 minutos)
docker compose up -d --build
docker compose ps
```

Todos los servicios deben quedar en estado `running` (mysql en `healthy`). Comprueba desde tu PC:
`http://TU_IP/api/salud` → `{"ok":true,...}` y `http://TU_IP/api/ofertas` → lista de 8 productos
(el catálogo demo aparece 10–30 segundos después de arrancar).

## 4. Conectar la app

En `gradle.properties` del proyecto Android: `API_URL=http://TU_IP/` (con `/` final y **sin puerto**).
Luego Sync Gradle → Clean Project → Run. Cuentas demo (clave `demo123`): `comprador@demo.cl`, `proveedor@demo.cl`, `admin@demo.cl`.

## 5. Comandos útiles

```bash
docker compose logs -f ofertas-service     # ver logs (Ctrl+C para salir)
docker compose logs --tail=50 usuarios-service
docker compose restart ofertas-service
docker compose down                        # detiene (los datos se conservan en volúmenes)
docker compose up -d --build               # actualizar tras cambiar el código
docker compose exec mysql mysql -uroot -p  # entrar a MySQL (pide MYSQL_ROOT_PASSWORD)
```

Respaldo de las bases: `docker compose exec mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --databases usuarios_db ofertas_db' > respaldo.sql`

## 6. Problemas frecuentes

| Síntoma | Causa probable |
| --- | --- |
| `docker compose ps` muestra un servicio reiniciándose | `docker compose logs <servicio>`: suele ser una clave de `.env` vacía o `JWT_SECRET` de menos de 32 caracteres |
| Compilación termina con `Killed` | Falta memoria: usa t3.small y crea el swap del paso 3 |
| `/api/ofertas` devuelve `[]` | El catálogo demo aún se está creando (espera 30 s) o `SEED_DEMO=false` |
| Cambiaste una contraseña de MySQL en `.env` y no funciona | La base se inicializa solo la primera vez: `docker compose down -v` (borra los datos) y vuelve a levantar |
| La app no conecta | Probar `http://TU_IP/api/salud` en el navegador del teléfono; revisar el security group (puerto 80) |

## 7. Seguridad

- Las cuentas demo usan la clave pública `demo123`. Para uso real: `SEED_DEMO=false` y define `ADMIN_EMAIL` / `ADMIN_PASSWORD` en `.env`.
- Con HTTP las contraseñas viajan sin cifrar. Para datos reales usa un dominio + HTTPS (por ejemplo Caddy o nginx con Certbot) y `PERMITIR_HTTP=false` en la app.
- Cuando termines, apaga la instancia (Stop) y libera la Elastic IP para no generar cargos.
