// Uso: node scripts/crear-admin.js correo@dominio.cl "Nombre" "contraseña"
const bcrypt = require('bcryptjs');
const { abrir } = require('../src/db');

const [correo, nombre, password] = process.argv.slice(2);
if (!correo || !nombre || !password || password.length < 8) {
  console.error('Uso: node scripts/crear-admin.js correo "Nombre" "contraseña (mín. 8)"');
  process.exit(1);
}
const db = abrir();
const hash = bcrypt.hashSync(password, 10);
const c = correo.trim().toLowerCase();
const existe = db.prepare('SELECT id FROM usuarios WHERE correo = ?').get(c);
if (existe) {
  db.prepare("UPDATE usuarios SET passwordHash = ?, rol = 'ADMINISTRADOR', estado = 'APROBADO' WHERE id = ?").run(hash, existe.id);
  console.log(`Cuenta existente actualizada como administrador: ${c}`);
} else {
  db.prepare("INSERT INTO usuarios (nombre, correo, passwordHash, rol, estado) VALUES (?,?,?,'ADMINISTRADOR','APROBADO')").run(nombre, c, hash);
  console.log(`Administrador creado: ${c}`);
}
