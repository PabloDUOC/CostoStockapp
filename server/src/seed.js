const bcrypt = require('bcryptjs');
const { factor } = require('./co2');

const PASSWORD_DEMO = 'demo123';

// minutos === null -> producto sin vencimiento (fuera de oferta: precio de oferta == original)
const productos = [
  ['Silla de oficina ergonómica', 'Respaldo con soporte lumbar, caja con detalles de embalaje.', 'Oficina', 79000, 45000, 8, 14.0, 8, 'Av. Providencia 1234, Providencia', -33.4260, -70.6170, 'builtin:producto_silla_oficina'],
  ['Pack 4 sillas de comedor', 'Madera de pino, stock de temporada anterior.', 'Muebles', 120000, 69000, 6, 24.0, 300, 'Av. Irarrázaval 2100, Ñuñoa', -33.4540, -70.6040, 'builtin:producto_sillas_comedor'],
  ['Mesa de comedor 6 personas', 'Tablero de melamina 160x90 cm, desarmable.', 'Muebles', 189000, 129000, 3, 38.0, 1440, 'Av. Apoquindo 4500, Las Condes', -33.4130, -70.5820, 'builtin:producto_mesa_comedor'],
  ['Caja de fideos (12 un.)', 'Fideos tallarín 400 g, caja con envase dañado.', 'Abarrotes', 9600, 5400, 25, 4.8, 120, 'Mercado Central, Santiago Centro', -33.4330, -70.6520, 'builtin:producto_fideos'],
  ['Estante metálico 5 repisas', 'Resistente hasta 50 kg por repisa.', 'Hogar y decoración', 45000, 29000, 10, 12.0, 45, 'Av. Pajaritos 3000, Maipú', -33.5100, -70.7580, 'builtin:producto_estante'],
  ['Escritorio melamina 120 cm', 'Producto a precio normal, sin vencimiento.', 'Oficina', 59000, 59000, 5, 22.0, null, 'Av. Vicuña Mackenna 800, Santiago Centro', -33.4480, -70.6300, 'builtin:producto_escritorio'],
  ['Mesa de centro', 'Producto a precio normal, sin vencimiento.', 'Muebles', 42000, 42000, 7, 11.0, null, 'Av. Los Leones 600, Providencia', -33.4290, -70.6000, 'builtin:producto_mesa_centro'],
  ['Arroz grado 1 (saco 10 kg)', 'Producto a precio normal, sin vencimiento.', 'Abarrotes', 12900, 12900, 30, 10.0, null, 'Av. Grecia 1500, Ñuñoa', -33.4650, -70.5800, 'builtin:producto_arroz']
];

function crearUsuarioSiNoExiste(db, nombre, correo, rol, estado = 'APROBADO') {
  const existente = db.prepare('SELECT id FROM usuarios WHERE correo = ?').get(correo);
  if (existente) return existente.id;
  const hash = bcrypt.hashSync(PASSWORD_DEMO, 10);
  return db.prepare('INSERT INTO usuarios (nombre, correo, passwordHash, rol, estado) VALUES (?,?,?,?,?)')
    .run(nombre, correo, hash, rol, estado).lastInsertRowid;
}

/** Carga datos de demostración. Es idempotente y renueva ofertas vencidas o agotadas. */
function sembrar(db) {
  const ahora = Date.now();
  crearUsuarioSiNoExiste(db, 'Camila Comprador', 'comprador@demo.cl', 'COMPRADOR');
  crearUsuarioSiNoExiste(db, 'Administrador', 'admin@demo.cl', 'ADMINISTRADOR');
  const proveedorId = Number(crearUsuarioSiNoExiste(db, 'Muebles y Abarrotes Don Pedro', 'proveedor@demo.cl', 'PROVEEDOR'));

  const buscar = db.prepare('SELECT * FROM ofertas WHERE titulo = ? AND proveedorId = ?');
  const insertar = db.prepare(`INSERT INTO ofertas
    (proveedorId, titulo, descripcion, categoria, precioOriginal, precioOferta, stock, pesoKg, factorCo2,
     vigenciaMillis, direccion, latitud, longitud, fotoPath, enOferta, estado)
    VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, 'APROBADO')`);
  const renovar = db.prepare('UPDATE ofertas SET vigenciaMillis = ?, stock = ?, fotoPath = ? WHERE id = ?');

  for (const [titulo, desc, cat, original, oferta, stock, peso, minutos, dir, lat, lon, foto] of productos) {
    const vigencia = minutos == null ? null : ahora + minutos * 60_000;
    const e = buscar.get(titulo, proveedorId);
    if (!e) {
      insertar.run(proveedorId, titulo, desc, cat, original, oferta, stock, peso, factor(cat), vigencia, dir, lat, lon, foto, minutos == null ? 0 : 1);
    } else {
      const vencida = e.vigenciaMillis != null && e.vigenciaMillis < ahora;
      if (vencida || e.stock === 0) renovar.run(vigencia, stock, e.fotoPath ?? foto, e.id);
    }
  }
}

module.exports = { sembrar, PASSWORD_DEMO };
