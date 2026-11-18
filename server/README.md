# Costo Stock API (servidor en AWS EC2)

API REST en **Node.js + Express** con la base de datos **SQLite** (usuarios, ofertas y compras).
La app Android ya no guarda esos datos en el teléfono: los pide a este servidor.
**Los favoritos siguen guardándose solo en el teléfono** (Room).

```
App Android ──HTTP/JSON (Retrofit)──▶  EC2: Node.js (Express)  ──▶  costostock.db (SQLite) + /uploads (fotos)
   └─ Room local: favoritos
```

> ¿Por qué la app no se conecta directo a la base de datos? Porque habría que exponer el puerto de la
> base a internet y guardar sus credenciales dentro del APK (cualquiera podría extraerlas). La API
> es el único punto de entrada: valida los datos, controla los roles y ejecuta las compras en una transacción.

## 1. Probarlo en tu PC (opcional, antes de subirlo a AWS)

```bash
cd server
npm install
npm test        # 10 pruebas de integración
npm start       # http://localhost:3000/api/salud
```

El emulador de Android ve tu PC en `http://10.0.2.2:3000/` (valor por defecto de `API_URL`).

## 2. Crear la instancia EC2

1. Consola de AWS → **EC2 → Launch instance**.
2. Nombre `costostock`, AMI **Ubuntu Server 24.04 LTS**, tipo **t3.micro** (o t2.micro del free tier).
3. Crea o elige un **key pair** (.pem) y guárdalo: lo necesitas para entrar por SSH.
4. **Security group** (reglas de entrada):
   | Tipo | Puerto | Origen |
   | --- | --- | --- |
   | SSH | 22 | Mi IP (no `0.0.0.0/0`) |
   | TCP personalizado | 3000 | `0.0.0.0/0` (la app) |
   | HTTP / HTTPS | 80 / 443 | `0.0.0.0/0` (solo si usarás HTTPS, ver sección 5) |
5. Almacenamiento: 8–10 GB está bien.
6. Una vez creada, asóciale una **Elastic IP** (EC2 → Elastic IPs → Allocate → Associate) para que la IP pública no cambie al reiniciar.

## 3. Instalar y arrancar el servidor

Desde tu PC (reemplaza la ruta del .pem y la IP):

```bash
# copiar el proyecto (sin node_modules)
scp -i costostock.pem -r server ubuntu@TU_IP_EC2:/home/ubuntu/costostock-server
ssh -i costostock.pem ubuntu@TU_IP_EC2
```

Dentro de la instancia:

```bash
# Node.js 22
curl -fsSL https://deb.nodesource.com/setup_22.x | sudo -E bash -
sudo apt-get install -y nodejs build-essential python3

mkdir -p ~/costostock && mv ~/costostock-server ~/costostock/server
cd ~/costostock/server
npm ci --omit=dev

# carpeta persistente para la base de datos y las fotos
sudo mkdir -p /var/lib/costostock/uploads && sudo chown -R ubuntu:ubuntu /var/lib/costostock

cp .env.example .env
nano .env              # pon un JWT_SECRET propio: openssl rand -hex 48

# prueba rápida
node src/index.js      # Ctrl+C para detener

# dejarlo como servicio (se inicia solo y se reinicia si falla)
sudo cp costostock.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now costostock
sudo systemctl status costostock
curl http://localhost:3000/api/salud
```

Desde tu PC, comprueba que es accesible: `http://TU_IP_EC2:3000/api/salud` debe responder `{"ok":true,...}`.

**Subir tu base de datos actual**: la app ya no tiene una base local con datos reales (solo datos de
demostración, que el servidor crea solo con `SEED_DEMO=true`). Si quieres llevar datos propios, crea
un archivo SQLite con las tablas de `src/db.js` y cópialo a `/var/lib/costostock/costostock.db` con `scp`
(con el servicio detenido: `sudo systemctl stop costostock`).

## 4. Conectar la app Android

En `gradle.properties` (raíz del proyecto Android) cambia:

```
API_URL=http://TU_IP_EC2:3000/
PERMITIR_HTTP=true
```

Luego **Sync Gradle** y ejecuta la app. Cuentas de demostración (clave `demo123`):
`comprador@demo.cl`, `proveedor@demo.cl`, `admin@demo.cl`.

## 5. HTTPS (recomendado antes de usar datos reales)

Con HTTP las contraseñas viajan sin cifrar. Con un dominio apuntando a tu Elastic IP (registro A):

```bash
sudo apt-get install -y caddy
sudo tee /etc/caddy/Caddyfile <<'CADDY'
api.tudominio.cl {
    reverse_proxy localhost:3000
}
CADDY
sudo systemctl restart caddy
```

Caddy obtiene el certificado solo. Después, en `gradle.properties`:
`API_URL=https://api.tudominio.cl/` y `PERMITIR_HTTP=false`, y cierra el puerto 3000 en el security group.

## 6. Seguridad y mantenimiento

- **Administrador real:** `node scripts/crear-admin.js correo@dominio.cl "Nombre" "clave-segura"` y luego `SEED_DEMO=false` en `.env` (las cuentas demo usan la clave pública `demo123`).
- Las contraseñas se guardan con **bcrypt** y la sesión usa **JWT** (30 días). Los intentos de login están limitados.
- **Respaldo** de la base y las fotos: `sqlite3 /var/lib/costostock/costostock.db ".backup '/tmp/respaldo.db'"` y copiar `/var/lib/costostock/uploads`; se puede automatizar con cron + `aws s3 cp`.
- Logs: `sudo journalctl -u costostock -f`.
- Actualizar: copiar el código nuevo, `npm ci --omit=dev` y `sudo systemctl restart costostock`.
- Si necesitas más de una instancia o muchos usuarios simultáneos, el siguiente paso es migrar a PostgreSQL en **Amazon RDS** (las consultas están en `src/app.js`).

## 7. Endpoints

| Método | Ruta | Acceso |
| --- | --- | --- |
| GET | `/api/salud` | Público |
| POST | `/api/auth/registro`, `/api/auth/login` | Público |
| GET | `/api/usuarios/me` | Sesión |
| GET | `/api/ofertas`, `/api/ofertas?ids=1,2`, `/api/ofertas/:id` | Público |
| GET / POST | `/api/mis-ofertas`, `/api/ofertas`, `/api/mis-metricas` | Proveedor (publicar: aprobado) |
| GET / POST | `/api/admin/proveedores-pendientes`, `/api/admin/ofertas-pendientes`, `/api/admin/.../resolver` | Administrador |
| POST / GET | `/api/compras`, `/api/compras/:id`, `/api/compras/co2-total` | Comprador |
