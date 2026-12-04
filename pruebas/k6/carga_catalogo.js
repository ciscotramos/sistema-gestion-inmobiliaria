// Prueba de rendimiento con k6 del Sistema Web de Gestión Inmobiliaria.
//
// Solo usa endpoints públicos de LECTURA (catálogo, detalle, distritos,
// características): no crea ni modifica datos en la base de producción.
//
// Uso:
//   k6 run pruebas/k6/carga_catalogo.js                                  (carga gradual)
//   k6 run -e PERFIL=humo pruebas/k6/carga_catalogo.js                   (verificación rápida)
//   k6 run -e PERFIL=estres pruebas/k6/carga_catalogo.js
//   k6 run -e PERFIL=resistencia pruebas/k6/carga_catalogo.js
//   k6 run -e BASE_URL=http://localhost:8080 pruebas/k6/carga_catalogo.js
//   k6 run --summary-export=resultados/resumen.json pruebas/k6/carga_catalogo.js
//
// Criterios de aceptación alineados con el SLA del informe:
//   P95 <= 600 ms y tasa de errores <= 0.5 %.
import http from 'k6/http';
import { check, group, sleep } from 'k6';

const BASE = (__ENV.BASE_URL || 'https://sistema-gestion-inmobiliaria.onrender.com').replace(/\/$/, '');
const PERFIL = __ENV.PERFIL || 'carga';

const PERFILES = {
  // 1 usuario durante 1 minuto: confirma que los flujos responden antes de cargar
  humo: [{ duration: '1m', target: 1 }],
  // Subida progresiva hasta la carga esperada y meseta de 5 minutos
  carga: [
    { duration: '1m', target: 10 },
    { duration: '2m', target: 30 },
    { duration: '5m', target: 30 },
    { duration: '1m', target: 0 },
  ],
  // Supera la carga esperada para encontrar el punto de degradación
  estres: [
    { duration: '2m', target: 30 },
    { duration: '2m', target: 60 },
    { duration: '2m', target: 100 },
    { duration: '2m', target: 0 },
  ],
  // Carga constante prolongada: fugas de memoria o agotamiento del pool HikariCP
  resistencia: [
    { duration: '2m', target: 20 },
    { duration: '30m', target: 20 },
    { duration: '1m', target: 0 },
  ],
};

export const options = {
  stages: PERFILES[PERFIL] || PERFILES.carga,
  // Render (plan gratuito) puede tardar más de 1 minuto en despertar
  setupTimeout: '300s',
  // Los umbrales se aplican solo a las peticiones medidas (etiqueta "medido"),
  // no al calentamiento de setup(), que incluye el arranque en frío de Render.
  thresholds: {
    'http_reqs{medido:si}': ['count>0'],            // sin peticiones la prueba no es válida
    'checks{medido:si}': ['rate>0.99'],
    'http_req_duration{medido:si}': ['p(95)<600'],   // SLA: P95 <= 600 ms
    'http_req_failed{medido:si}': ['rate<0.005'],    // SLA: errores <= 0.5 %
    'http_req_duration{flujo:catalogo}': ['p(95)<600'],
    'http_req_duration{flujo:detalle}': ['p(95)<600'],
  },
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
};

// Render (plan gratuito) suspende el servicio por inactividad: se "despierta"
// antes de medir para no contar el arranque en frío como latencia del sistema.
export function setup() {
  let r = null;
  for (let intento = 1; intento <= 5; intento++) {
    r = http.get(`${BASE}/actuator/health`, { timeout: '55s', tags: { flujo: 'calentamiento' } });
    if (r.status === 200) break;
    console.log(`Calentamiento ${intento}/5: HTTP ${r.status}; Render aún está despertando...`);
  }
  if (!r || r.status !== 200) {
    throw new Error(`El backend no respondió al calentamiento (HTTP ${r ? r.status : 'sin respuesta'}) en ${BASE}`);
  }
  const lista = http.get(`${BASE}/api/propiedades?page=0&size=50`, { timeout: '60s', tags: { flujo: 'calentamiento' } });
  const ids = (lista.json('content') || []).map((p) => p.id);
  if (ids.length === 0) {
    throw new Error('El catálogo no devolvió propiedades; no hay datos para la prueba de detalle.');
  }
  return { ids };
}

export default function (data) {
  group('catalogo', () => {
    const r = http.get(`${BASE}/api/propiedades?page=0&size=12`, { tags: { flujo: 'catalogo', medido: 'si' } });
    check(r, { 'catálogo 200': (x) => x.status === 200 }, { medido: 'si' });
  });

  group('detalle', () => {
    const id = data.ids[Math.floor(Math.random() * data.ids.length)];
    const r = http.get(`${BASE}/api/propiedades/${id}`, { tags: { flujo: 'detalle', medido: 'si' } });
    check(r, { 'detalle 200': (x) => x.status === 200 }, { medido: 'si' });
  });

  group('filtros', () => {
    const d = http.get(`${BASE}/api/distritos`, { tags: { flujo: 'filtros', medido: 'si' } });
    const c = http.get(`${BASE}/api/caracteristicas`, { tags: { flujo: 'filtros', medido: 'si' } });
    check(d, { 'distritos 200': (x) => x.status === 200 }, { medido: 'si' });
    check(c, { 'características 200': (x) => x.status === 200 }, { medido: 'si' });
  });

  // Tiempo de lectura de un usuario real entre páginas
  sleep(1 + Math.random() * 2);
}
