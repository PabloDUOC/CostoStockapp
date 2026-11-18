const config = require('./config');
const { abrir } = require('./db');
const { sembrar } = require('./seed');
const { crearApp } = require('./app');

if (config.produccion && config.jwtSecret.startsWith('solo-para-desarrollo')) {
  console.error('ERROR: define JWT_SECRET en producción (ver server/README.md).');
  process.exit(1);
}

const db = abrir();
if (config.sembrarDemo) sembrar(db);

const app = crearApp(db);
app.listen(config.puerto, '0.0.0.0', () => {
  console.log(`Costo Stock API escuchando en el puerto ${config.puerto} (BD: ${config.dbPath})`);
});
