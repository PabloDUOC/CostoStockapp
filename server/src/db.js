const fs = require('fs');
const path = require('path');
const Database = require('better-sqlite3');
const config = require('./config');

function abrir(dbPath = config.dbPath) {
  if (dbPath !== ':memory:') fs.mkdirSync(path.dirname(dbPath), { recursive: true });
  const db = new Database(dbPath);
  db.pragma('journal_mode = WAL');
  db.pragma('foreign_keys = ON');
  db.exec(`
    CREATE TABLE IF NOT EXISTS usuarios (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      nombre TEXT NOT NULL,
      correo TEXT NOT NULL UNIQUE,
      passwordHash TEXT NOT NULL,
      rol TEXT NOT NULL CHECK (rol IN ('COMPRADOR','PROVEEDOR','ADMINISTRADOR')),
      estado TEXT NOT NULL DEFAULT 'APROBADO' CHECK (estado IN ('PENDIENTE','APROBADO','RECHAZADO'))
    );

    CREATE TABLE IF NOT EXISTS ofertas (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      proveedorId INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
      titulo TEXT NOT NULL,
      descripcion TEXT NOT NULL,
      categoria TEXT NOT NULL,
      precioOriginal INTEGER NOT NULL,
      precioOferta INTEGER NOT NULL,
      stock INTEGER NOT NULL CHECK (stock >= 0),
      pesoKg REAL NOT NULL,
      factorCo2 REAL NOT NULL,
      vigenciaMillis INTEGER,
      direccion TEXT NOT NULL,
      latitud REAL,
      longitud REAL,
      fotoPath TEXT,
      enOferta INTEGER NOT NULL DEFAULT 1,
      estado TEXT NOT NULL DEFAULT 'PENDIENTE' CHECK (estado IN ('PENDIENTE','APROBADO','RECHAZADO'))
    );
    CREATE INDEX IF NOT EXISTS idx_ofertas_proveedor ON ofertas(proveedorId);

    CREATE TABLE IF NOT EXISTS compras (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      compradorId INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
      ofertaId INTEGER NOT NULL REFERENCES ofertas(id) ON DELETE CASCADE,
      cantidad INTEGER NOT NULL CHECK (cantidad >= 1),
      total INTEGER NOT NULL,
      co2Evitado REAL NOT NULL,
      codigoVoucher TEXT NOT NULL UNIQUE,   -- RN-04: código irrepetible
      fechaMillis INTEGER NOT NULL
    );
    CREATE INDEX IF NOT EXISTS idx_compras_comprador ON compras(compradorId);
    CREATE INDEX IF NOT EXISTS idx_compras_oferta ON compras(ofertaId);
  `);
  return db;
}

module.exports = { abrir };
