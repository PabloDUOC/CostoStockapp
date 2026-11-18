// Mismo dataset ficticio que la app (kg de CO2 por kg de producto). RN-05.
const categorias = {
  'Abarrotes': 1.8,
  'Muebles': 2.6,
  'Hogar y decoración': 1.5,
  'Oficina': 1.9,
  'Electrodomésticos': 3.8,
  'Ferretería': 2.2
};

const factor = (categoria) => categorias[categoria] ?? 1.0;
const evitado = (pesoKg, cantidad, factorCo2) => pesoKg * cantidad * factorCo2;

module.exports = { categorias, factor, evitado };
