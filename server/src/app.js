const crypto = require('crypto');
const fs = require('fs');
const path = require('path');
const express = require('express');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const config = require('./config');
const co2 = require('./co2');

class ApiError extends Error {
  constructor(status, mensaje, codigo) {
    super(mensaje);
    this.status = status;
    this.codigo = codigo;
  }
}

const ALFABETO = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'; // sin I, O, 0, 1
const codigoVoucher = () =>
  'CS-' + Array.from({ length: 8 }, () => ALFABETO[crypto.randomInt(ALFABETO.length)]).join('');

const regexCorreo = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
const esEntero = (v) => Number.isInteger(v);

// ---- Mapeo de filas SQLite -> JSON (lo que espera la app Android) ----
const usuarioJson = (u) => ({ id: u.id, nombre: u.nombre, correo: u.correo, rol: u.rol, estado: u.estado });
const ofertaJson = (o) => ({
  id: o.id, proveedorId: o.proveedorId, titulo: o.titulo, descripcion: o.descripcion, categoria: o.categoria,
  precioOriginal: o.precioOriginal, precioOferta: o.precioOferta, stock: o.stock, pesoKg: o.pesoKg,
  factorCo2: o.factorCo2, vigenciaMillis: o.vigenciaMillis, direccion: o.direccion,
  latitud: o.latitud, longitud: o.longitud, fotoPath: o.fotoPath, enOferta: !!o.enOferta, estado: o.estado
});
const compraJson = (c) => ({
  id: c.id, compradorId: c.compradorId, ofertaId: c.ofertaId, cantidad: c.cantidad, total: c.total,
  co2Evitado: c.co2Evitado, codigoVoucher: c.codigoVoucher, fechaMillis: c.fechaMillis
});
const OFERTA_COLS = 'id, proveedorId, titulo, descripcion, categoria, precioOriginal, precioOferta, stock, pesoKg, factorCo2, vigenciaMillis, direccion, latitud, longitud, fotoPath, enOferta, estado';

function crearApp(db, opciones = {}) {
  const app = express();
  const uploadsDir = opciones.uploadsDir || config.uploadsDir;
  fs.mkdirSync(uploadsDir, { recursive: true });

  app.disable('x-powered-by');
  app.use(express.json({ limit: '8mb' })); // la foto viaja en base64 dentro del JSON
  app.use('/uploads', express.static(uploadsDir, { maxAge: '7d' }));

  // ---------- Autenticación ----------
  const firmar = (u) => jwt.sign({ sub: u.id, rol: u.rol }, config.jwtSecret, { expiresIn: config.jwtExpira });

  function cargarUsuario(req) {
    const h = req.headers.authorization || '';
    if (!h.startsWith('Bearer ')) return null;
    try {
      const payload = jwt.verify(h.slice(7), config.jwtSecret);
      return db.prepare('SELECT * FROM usuarios WHERE id = ?').get(payload.sub) || null;
    } catch {
      return null;
    }
  }
  // Adjunta req.usuario si hay un token válido (sin exigirlo).
  const opcional = (req, _res, next) => { req.usuario = cargarUsuario(req); next(); };
  const requerir = (...roles) => (req, _res, next) => {
    const u = cargarUsuario(req);
    if (!u) return next(new ApiError(401, 'Debes iniciar sesión.'));
    if (roles.length && !roles.includes(u.rol)) return next(new ApiError(403, 'No tienes permiso para esta acción.'));
    req.usuario = u;
    next();
  };

  // Límite simple de intentos de login (por IP + correo) contra fuerza bruta.
  const intentos = new Map();
  const VENTANA_MS = 15 * 60_000;
  const MAX_INTENTOS = 10;
  function limitarLogin(clave) {
    const ahora = Date.now();
    const r = intentos.get(clave);
    if (!r || ahora - r.desde > VENTANA_MS) { intentos.set(clave, { n: 1, desde: ahora }); return; }
    r.n += 1;
    if (r.n > MAX_INTENTOS) throw new ApiError(429, 'Demasiados intentos. Espera unos minutos.');
  }

  const api = express.Router();

  api.get('/salud', (_req, res) => res.json({ ok: true, hora: Date.now() }));

  api.post('/auth/registro', (req, res) => {
    const { nombre, correo, password, rol } = req.body || {};
    if (typeof nombre !== 'string' || nombre.trim().length < 3) throw new ApiError(400, 'Nombre inválido (mínimo 3 caracteres).');
    if (typeof correo !== 'string' || !regexCorreo.test(correo.trim())) throw new ApiError(400, 'Formato de correo inválido.');
    if (typeof password !== 'string' || password.length < 6) throw new ApiError(400, 'La contraseña debe tener al menos 6 caracteres.');
    // El administrador no se puede crear desde la app (solo con scripts/crear-admin.js).
    if (rol !== 'COMPRADOR' && rol !== 'PROVEEDOR') throw new ApiError(400, 'Rol inválido.');
    const correoNorm = correo.trim().toLowerCase();
    if (db.prepare('SELECT 1 FROM usuarios WHERE correo = ?').get(correoNorm))
      throw new ApiError(409, 'Correo ya registrado', 'CORREO_DUPLICADO');
    const estado = rol === 'PROVEEDOR' ? 'PENDIENTE' : 'APROBADO';
    const hash = bcrypt.hashSync(password, 10);
    let id;
    try {
      id = db.prepare('INSERT INTO usuarios (nombre, correo, passwordHash, rol, estado) VALUES (?,?,?,?,?)')
        .run(nombre.trim(), correoNorm, hash, rol, estado).lastInsertRowid;
    } catch (e) {
      if (String(e.code).startsWith('SQLITE_CONSTRAINT')) throw new ApiError(409, 'Correo ya registrado', 'CORREO_DUPLICADO');
      throw e;
    }
    const u = db.prepare('SELECT * FROM usuarios WHERE id = ?').get(id);
    res.status(201).json({ token: firmar(u), usuario: usuarioJson(u) });
  });

  api.post('/auth/login', (req, res) => {
    const { correo, password } = req.body || {};
    if (typeof correo !== 'string' || typeof password !== 'string') throw new ApiError(400, 'Faltan datos.');
    const correoNorm = correo.trim().toLowerCase();
    limitarLogin(`${req.ip}|${correoNorm}`);
    const u = db.prepare('SELECT * FROM usuarios WHERE correo = ?').get(correoNorm);
    if (!u || !bcrypt.compareSync(password, u.passwordHash)) throw new ApiError(401, 'Correo o contraseña incorrectos.');
    intentos.delete(`${req.ip}|${correoNorm}`);
    res.json({ token: firmar(u), usuario: usuarioJson(u) });
  });

  api.get('/usuarios/me', requerir(), (req, res) => res.json(usuarioJson(req.usuario)));

  // ---------- Catálogo (público: se puede explorar sin cuenta) ----------
  api.get('/ofertas', (req, res) => {
    if (req.query.ids !== undefined) {
      // Productos favoritos: aprobados aunque estén agotados o vencidos (la app los marca como no disponibles).
      const ids = String(req.query.ids).split(',').map(Number).filter((n) => Number.isInteger(n) && n > 0).slice(0, 200);
      if (ids.length === 0) return res.json([]);
      const filas = db.prepare(`SELECT ${OFERTA_COLS} FROM ofertas WHERE estado = 'APROBADO' AND id IN (${ids.map(() => '?').join(',')})`).all(...ids);
      return res.json(filas.map(ofertaJson));
    }
    const filas = db.prepare(`SELECT ${OFERTA_COLS} FROM ofertas WHERE stock > 0 AND estado = 'APROBADO'`).all();
    res.json(filas.map(ofertaJson));
  });

  api.get('/ofertas/:id', opcional, (req, res) => {
    const o = db.prepare(`SELECT ${OFERTA_COLS} FROM ofertas WHERE id = ?`).get(Number(req.params.id));
    if (!o) throw new ApiError(404, 'La oferta no existe.');
    const u = req.usuario;
    const puedeVer = o.estado === 'APROBADO' || (u && (u.rol === 'ADMINISTRADOR' || u.id === o.proveedorId));
    if (!puedeVer) throw new ApiError(404, 'La oferta no existe.');
    res.json(ofertaJson(o));
  });

  // ---------- Proveedor ----------
  api.get('/mis-ofertas', requerir('PROVEEDOR'), (req, res) => {
    const filas = db.prepare(`SELECT ${OFERTA_COLS} FROM ofertas WHERE proveedorId = ? ORDER BY id DESC`).all(req.usuario.id);
    res.json(filas.map(ofertaJson));
  });

  // RN-07: métricas solo de las ofertas del proveedor autenticado.
  api.get('/mis-metricas', requerir('PROVEEDOR'), (req, res) => {
    const m = db.prepare(`SELECT COALESCE(SUM(c.cantidad), 0) AS unidades, COALESCE(SUM(c.total), 0) AS ingresos,
      COALESCE(SUM(c.co2Evitado), 0.0) AS co2 FROM compras c INNER JOIN ofertas o ON o.id = c.ofertaId
      WHERE o.proveedorId = ?`).get(req.usuario.id);
    res.json(m);
  });

  function guardarFoto(base64) {
    if (!base64) return null;
    if (typeof base64 !== 'string') throw new ApiError(400, 'Foto inválida.');
    const buf = Buffer.from(base64.replace(/^data:image\/\w+;base64,/, ''), 'base64');
    if (buf.length === 0 || buf.length > 6 * 1024 * 1024) throw new ApiError(400, 'La foto es demasiado grande (máx. 6 MB).');
    const esJpeg = buf[0] === 0xff && buf[1] === 0xd8;
    const esPng = buf[0] === 0x89 && buf[1] === 0x50 && buf[2] === 0x4e && buf[3] === 0x47;
    if (!esJpeg && !esPng) throw new ApiError(400, 'La foto debe ser JPG o PNG.');
    const nombre = `${crypto.randomBytes(12).toString('hex')}.${esPng ? 'png' : 'jpg'}`;
    fs.writeFileSync(path.join(uploadsDir, nombre), buf);
    return `/uploads/${nombre}`;
  }

  // RF-13 / RN-07: solo proveedores aprobados publican; la publicación queda PENDIENTE de revisión.
  api.post('/ofertas', requerir('PROVEEDOR'), (req, res) => {
    const p = req.usuario;
    if (p.estado !== 'APROBADO') throw new ApiError(403, 'Tu cuenta aún no está aprobada.');
    const b = req.body || {};
    const txt = (v, min, msg) => { if (typeof v !== 'string' || v.trim().length < min) throw new ApiError(400, msg); return v.trim(); };
    const titulo = txt(b.titulo, 3, 'Título inválido (mínimo 3 caracteres).');
    const descripcion = txt(b.descripcion, 10, 'Descripción inválida (mínimo 10 caracteres).');
    const direccion = txt(b.direccion, 5, 'Dirección inválida (mínimo 5 caracteres).');
    if (!(b.categoria in co2.categorias)) throw new ApiError(400, 'Categoría inválida.');
    if (!esEntero(b.precioOriginal) || b.precioOriginal <= 0) throw new ApiError(400, 'El precio original debe ser mayor que 0.');
    if (!esEntero(b.stock) || b.stock < 1) throw new ApiError(400, 'El stock debe ser al menos 1.');
    if (typeof b.pesoKg !== 'number' || !(b.pesoKg > 0)) throw new ApiError(400, 'El peso debe ser mayor que 0.');
    const enOferta = b.enOferta !== false;
    let precioOferta = b.precioOriginal;
    let vigencia = null;
    if (enOferta) {
      // RN-02: precio de oferta mayor que 0 y menor que el original.
      if (!esEntero(b.precioOferta) || b.precioOferta <= 0 || b.precioOferta >= b.precioOriginal)
        throw new ApiError(400, 'El precio de oferta debe ser mayor que 0 y menor que el precio original.');
      precioOferta = b.precioOferta;
      const ahora = Date.now();
      if (!esEntero(b.vigenciaMillis) || b.vigenciaMillis <= ahora)
        throw new ApiError(400, 'La fecha y hora de término deben ser futuras.');
      if (b.vigenciaMillis > ahora + config.maxVigenciaDias * 86_400_000)
        throw new ApiError(400, `La vigencia máxima es de ${config.maxVigenciaDias} días.`);
      vigencia = b.vigenciaMillis;
    }
    const lat = typeof b.latitud === 'number' ? b.latitud : null;
    const lon = typeof b.longitud === 'number' ? b.longitud : null;
    const foto = guardarFoto(b.fotoBase64);
    const id = db.prepare(`INSERT INTO ofertas (proveedorId, titulo, descripcion, categoria, precioOriginal, precioOferta, stock,
      pesoKg, factorCo2, vigenciaMillis, direccion, latitud, longitud, fotoPath, enOferta, estado)
      VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?, 'PENDIENTE')`)
      .run(p.id, titulo, descripcion, b.categoria, b.precioOriginal, precioOferta, b.stock, b.pesoKg,
        co2.factor(b.categoria), vigencia, direccion, lat, lon, foto, enOferta ? 1 : 0).lastInsertRowid;
    res.status(201).json({ id: Number(id) });
  });

  // ---------- Administrador (moderación) ----------
  api.get('/admin/proveedores-pendientes', requerir('ADMINISTRADOR'), (_req, res) => {
    res.json(db.prepare("SELECT * FROM usuarios WHERE rol = 'PROVEEDOR' AND estado = 'PENDIENTE' ORDER BY id").all().map(usuarioJson));
  });

  api.get('/admin/ofertas-pendientes', requerir('ADMINISTRADOR'), (_req, res) => {
    const filas = db.prepare(`SELECT o.*, u.nombre AS proveedorNombre FROM ofertas o
      INNER JOIN usuarios u ON u.id = o.proveedorId WHERE o.estado = 'PENDIENTE' ORDER BY o.id`).all();
    res.json(filas.map((f) => ({ oferta: ofertaJson(f), proveedorNombre: f.proveedorNombre })));
  });

  const resolver = (tabla, filtroExtra) => (req, res) => {
    if (typeof req.body?.aprobar !== 'boolean') throw new ApiError(400, 'Indica aprobar: true o false.');
    const r = db.prepare(`UPDATE ${tabla} SET estado = ? WHERE id = ? ${filtroExtra}`)
      .run(req.body.aprobar ? 'APROBADO' : 'RECHAZADO', Number(req.params.id));
    if (r.changes === 0) throw new ApiError(404, 'No encontrado.');
    res.json({ ok: true });
  };
  api.post('/admin/proveedores/:id/resolver', requerir('ADMINISTRADOR'), resolver('usuarios', "AND rol = 'PROVEEDOR'"));
  api.post('/admin/ofertas/:id/resolver', requerir('ADMINISTRADOR'), resolver('ofertas', ''));

  // ---------- Compras ----------
  const detalleCompra = (f) => ({ compra: compraJson(f), titulo: f.titulo, direccion: f.direccion });
  const SELECT_DETALLE = `SELECT c.*, o.titulo AS titulo, o.direccion AS direccion FROM compras c
    INNER JOIN ofertas o ON o.id = c.ofertaId`;

  // RF-10 / RNF-08: descuento de stock + registro de la compra en UNA transacción.
  const comprarTx = db.transaction((compradorId, ofertaId, cantidad, ahora) => {
    const o = db.prepare('SELECT * FROM ofertas WHERE id = ?').get(ofertaId);
    if (!o) throw new ApiError(404, 'La oferta ya no existe.');
    if (o.estado !== 'APROBADO') throw new ApiError(409, 'El producto no está disponible.');
    if (o.vigenciaMillis != null && o.vigenciaMillis <= ahora) throw new ApiError(409, 'La oferta ya venció.');
    // RN-01 / RN-03: verifica y descuenta en una sola sentencia (evita vender la misma unidad dos veces).
    const r = db.prepare(`UPDATE ofertas SET stock = stock - ? WHERE id = ? AND stock >= ? AND estado = 'APROBADO'
      AND (vigenciaMillis IS NULL OR vigenciaMillis > ?)`).run(cantidad, ofertaId, cantidad, ahora);
    if (r.changes === 0) {
      throw new ApiError(409, o.stock <= 0 ? 'Lo sentimos, el stock se agotó.' : `Solo quedan ${o.stock} unidades disponibles.`);
    }
    let codigo = codigoVoucher(); // RN-04
    while (db.prepare('SELECT 1 FROM compras WHERE codigoVoucher = ?').get(codigo)) codigo = codigoVoucher();
    return db.prepare(`INSERT INTO compras (compradorId, ofertaId, cantidad, total, co2Evitado, codigoVoucher, fechaMillis)
      VALUES (?,?,?,?,?,?,?)`)
      .run(compradorId, ofertaId, cantidad, o.precioOferta * cantidad, co2.evitado(o.pesoKg, cantidad, o.factorCo2), codigo, ahora)
      .lastInsertRowid;
  });

  api.post('/compras', requerir('COMPRADOR'), (req, res) => {
    const { ofertaId, cantidad } = req.body || {};
    if (!esEntero(ofertaId) || !esEntero(cantidad)) throw new ApiError(400, 'Datos de compra inválidos.');
    if (cantidad < 1) throw new ApiError(400, 'Elige al menos 1 unidad.');
    const id = comprarTx(req.usuario.id, ofertaId, cantidad, Date.now());
    res.status(201).json({ compraId: Number(id) });
  });

  api.get('/compras/co2-total', requerir('COMPRADOR'), (req, res) => {
    const f = db.prepare('SELECT COALESCE(SUM(co2Evitado), 0.0) AS total FROM compras WHERE compradorId = ?').get(req.usuario.id);
    res.json({ total: f.total });
  });

  api.get('/compras', requerir('COMPRADOR'), (req, res) => {
    const filas = db.prepare(`${SELECT_DETALLE} WHERE c.compradorId = ? ORDER BY c.fechaMillis DESC`).all(req.usuario.id);
    res.json(filas.map(detalleCompra));
  });

  api.get('/compras/:id', requerir('COMPRADOR'), (req, res) => {
    const f = db.prepare(`${SELECT_DETALLE} WHERE c.id = ? AND c.compradorId = ?`).get(Number(req.params.id), req.usuario.id);
    if (!f) throw new ApiError(404, 'Compra no encontrada.');
    res.json(detalleCompra(f));
  });

  app.use('/api', api);
  app.use('/api', (_req, _res, next) => next(new ApiError(404, 'Ruta no encontrada.')));

  // ---------- Manejo de errores ----------
  // eslint-disable-next-line no-unused-vars
  app.use((err, _req, res, _next) => {
    if (err instanceof ApiError) return res.status(err.status).json({ mensaje: err.message, codigo: err.codigo });
    if (err.type === 'entity.too.large') return res.status(413).json({ mensaje: 'La solicitud es demasiado grande.' });
    if (err.type === 'entity.parse.failed') return res.status(400).json({ mensaje: 'JSON inválido.' });
    console.error(err);
    res.status(500).json({ mensaje: 'Error interno del servidor.' });
  });

  return app;
}

module.exports = { crearApp, ApiError };
