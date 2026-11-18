const test = require('node:test');
const assert = require('node:assert');
const os = require('os');
const fs = require('fs');
const path = require('path');
const { abrir } = require('../src/db');
const { sembrar } = require('../src/seed');
const { crearApp } = require('../src/app');

let servidor, base;
const subidas = fs.mkdtempSync(path.join(os.tmpdir(), 'cs-up-'));

test.before(async () => {
  const db = abrir(':memory:');
  sembrar(db);
  const app = crearApp(db, { uploadsDir: subidas });
  await new Promise((r) => { servidor = app.listen(0, r); });
  base = `http://127.0.0.1:${servidor.address().port}/api`;
});
test.after(() => servidor.close());

async function llamar(metodo, ruta, cuerpo, token) {
  const r = await fetch(base + ruta, {
    method: metodo,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: cuerpo ? JSON.stringify(cuerpo) : undefined
  });
  const texto = await r.text();
  return { status: r.status, json: texto ? JSON.parse(texto) : null };
}
const login = async (correo, password = 'demo123') => (await llamar('POST', '/auth/login', { correo, password })).json;
const PNG = Buffer.from('89504e470d0a1a0a0000000d49484452', 'hex').toString('base64');

test('catálogo público sin cuenta: ofertas aprobadas con stock', async () => {
  const r = await llamar('GET', '/ofertas');
  assert.equal(r.status, 200);
  assert.equal(r.json.length, 8);
  assert.equal(typeof r.json[0].enOferta, 'boolean');
  assert.ok(r.json.some((o) => o.vigenciaMillis === null));
});

test('login correcto, incorrecto y registro duplicado', async () => {
  const ok = await login('comprador@demo.cl');
  assert.ok(ok.token);
  assert.equal(ok.usuario.rol, 'COMPRADOR');
  assert.equal(ok.usuario.passwordHash, undefined);
  assert.equal((await llamar('POST', '/auth/login', { correo: 'comprador@demo.cl', password: 'mala' })).status, 401);
  const dup = await llamar('POST', '/auth/registro', { nombre: 'Otro', correo: 'COMPRADOR@demo.cl', password: '123456', rol: 'COMPRADOR' });
  assert.equal(dup.status, 409);
  assert.equal(dup.json.codigo, 'CORREO_DUPLICADO');
});

test('no se puede registrar un administrador desde la API', async () => {
  const r = await llamar('POST', '/auth/registro', { nombre: 'Hacker', correo: 'h@x.cl', password: '123456', rol: 'ADMINISTRADOR' });
  assert.equal(r.status, 400);
});

test('compra: descuenta stock, genera voucher único y CO2; historial y total', async () => {
  const { token } = await login('comprador@demo.cl');
  const ofertas = (await llamar('GET', '/ofertas')).json;
  const silla = ofertas.find((o) => o.titulo.startsWith('Silla de oficina'));
  const c = await llamar('POST', '/compras', { ofertaId: silla.id, cantidad: 2 }, token);
  assert.equal(c.status, 201);
  const det = (await llamar('GET', `/compras/${c.json.compraId}`, null, token)).json;
  assert.match(det.compra.codigoVoucher, /^CS-[A-Z2-9]{8}$/);
  assert.equal(det.compra.total, 90000);
  assert.ok(Math.abs(det.compra.co2Evitado - 53.2) < 1e-9); // 14 kg x 2 x 1.9
  assert.equal(det.titulo, silla.titulo);
  const despues = (await llamar('GET', `/ofertas/${silla.id}`)).json;
  assert.equal(despues.stock, silla.stock - 2);
  assert.equal((await llamar('GET', '/compras', null, token)).json.length, 1);
  assert.ok(Math.abs((await llamar('GET', '/compras/co2-total', null, token)).json.total - 53.2) < 1e-9);
});

test('compra: stock insuficiente se rechaza y no descuenta nada', async () => {
  const { token } = await login('comprador@demo.cl');
  const mesa = (await llamar('GET', '/ofertas')).json.find((o) => o.titulo.startsWith('Mesa de comedor'));
  const r = await llamar('POST', '/compras', { ofertaId: mesa.id, cantidad: mesa.stock + 1 }, token);
  assert.equal(r.status, 409);
  assert.match(r.json.mensaje, /Solo quedan/);
  assert.equal((await llamar('GET', `/ofertas/${mesa.id}`)).json.stock, mesa.stock);
});

test('compra exige sesión de comprador', async () => {
  assert.equal((await llamar('POST', '/compras', { ofertaId: 1, cantidad: 1 })).status, 401);
  const { token } = await login('proveedor@demo.cl');
  assert.equal((await llamar('POST', '/compras', { ofertaId: 1, cantidad: 1 }, token)).status, 403);
});

test('flujo proveedor -> admin: registro pendiente, aprobación, publicación y moderación', async () => {
  const reg = await llamar('POST', '/auth/registro', { nombre: 'Proveedor Nuevo', correo: 'nuevo@prov.cl', password: 'clave123', rol: 'PROVEEDOR' });
  assert.equal(reg.status, 201);
  assert.equal(reg.json.usuario.estado, 'PENDIENTE');
  const tp = reg.json.token;
  const oferta = {
    titulo: 'Lámpara de pie', descripcion: 'Lámpara metálica nueva con caja abierta', categoria: 'Hogar y decoración',
    precioOriginal: 30000, precioOferta: 18000, stock: 4, pesoKg: 3.5, enOferta: true,
    vigenciaMillis: Date.now() + 3 * 3600_000, direccion: 'Av. Matta 123, Santiago', latitud: -33.45, longitud: -70.65, fotoBase64: PNG
  };
  assert.equal((await llamar('POST', '/ofertas', oferta, tp)).status, 403); // aún no aprobado

  const { token: ta } = await login('admin@demo.cl');
  const pend = (await llamar('GET', '/admin/proveedores-pendientes', null, ta)).json;
  assert.equal(pend.length, 1);
  assert.equal((await llamar('GET', '/admin/proveedores-pendientes', null, tp)).status, 403);
  await llamar('POST', `/admin/proveedores/${pend[0].id}/resolver`, { aprobar: true }, ta);

  assert.equal((await llamar('POST', '/ofertas', { ...oferta, precioOferta: 30000 }, tp)).status, 400); // RN-02
  assert.equal((await llamar('POST', '/ofertas', { ...oferta, vigenciaMillis: Date.now() - 1000 }, tp)).status, 400);
  assert.equal((await llamar('POST', '/ofertas', { ...oferta, vigenciaMillis: Date.now() + 30 * 86400_000 }, tp)).status, 400);
  const creada = await llamar('POST', '/ofertas', oferta, tp);
  assert.equal(creada.status, 201);

  const antes = (await llamar('GET', '/ofertas')).json;
  assert.ok(!antes.some((o) => o.id === creada.json.id)); // pendiente: no visible al comprador
  const op = (await llamar('GET', '/admin/ofertas-pendientes', null, ta)).json;
  assert.equal(op[0].proveedorNombre, 'Proveedor Nuevo');
  assert.match(op[0].oferta.fotoPath, /^\/uploads\/.+\.png$/);
  await llamar('POST', `/admin/ofertas/${creada.json.id}/resolver`, { aprobar: true }, ta);
  assert.ok((await llamar('GET', '/ofertas')).json.some((o) => o.id === creada.json.id));

  const m = (await llamar('GET', '/mis-metricas', null, tp)).json;
  assert.deepEqual(m, { unidades: 0, ingresos: 0, co2: 0 });
});

test('producto sin oferta: precio normal y sin vencimiento', async () => {
  const { token } = await login('proveedor@demo.cl');
  const r = await llamar('POST', '/ofertas', {
    titulo: 'Repisa simple', descripcion: 'Repisa de madera sin descuento', categoria: 'Muebles', precioOriginal: 15000,
    stock: 3, pesoKg: 5, enOferta: false, direccion: 'Calle Falsa 123', vigenciaMillis: 123
  }, token);
  assert.equal(r.status, 201);
  const mis = (await llamar('GET', '/mis-ofertas', null, token)).json.find((o) => o.id === r.json.id);
  assert.equal(mis.enOferta, false);
  assert.equal(mis.vigenciaMillis, null);
  assert.equal(mis.precioOferta, 15000);
  assert.equal(mis.estado, 'PENDIENTE');
});

test('favoritos: consulta por ids devuelve ofertas aprobadas', async () => {
  const todas = (await llamar('GET', '/ofertas')).json;
  const ids = todas.slice(0, 3).map((o) => o.id).join(',');
  const r = await llamar('GET', `/ofertas?ids=${ids},9999,abc`);
  assert.equal(r.json.length, 3);
  assert.deepEqual((await llamar('GET', '/ofertas?ids=')).json, []);
});

test('oferta pendiente no es visible para el público', async () => {
  const { token } = await login('proveedor@demo.cl');
  const mis = (await llamar('GET', '/mis-ofertas', null, token)).json.find((o) => o.estado === 'PENDIENTE');
  assert.equal((await llamar('GET', `/ofertas/${mis.id}`)).status, 404);
  assert.equal((await llamar('GET', `/ofertas/${mis.id}`, null, token)).status, 200);
});
