const path = require('path');

const raiz = path.join(__dirname, '..');

module.exports = {
  puerto: parseInt(process.env.PORT || '3000', 10),
  // Obligatorio en producción: una cadena larga y aleatoria (ver README).
  jwtSecret: process.env.JWT_SECRET || 'solo-para-desarrollo-cambiar-en-produccion',
  jwtExpira: process.env.JWT_EXPIRA || '30d',
  dbPath: process.env.DB_PATH || path.join(raiz, 'data', 'costostock.db'),
  uploadsDir: process.env.UPLOADS_DIR || path.join(raiz, 'uploads'),
  // Carga el catálogo y las cuentas de demostración (desactívalo en producción real).
  sembrarDemo: (process.env.SEED_DEMO || 'true') !== 'false',
  produccion: process.env.NODE_ENV === 'production',
  maxVigenciaDias: 7
};
