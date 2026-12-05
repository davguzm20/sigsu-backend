import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend } from 'k6/metrics';
import { BASE_URL, JSON_HEADERS, auth, login } from './config.js';

const readDuration = new Trend('read_duration');
const writeDuration = new Trend('write_duration');

export const options = {
  scenarios: {
    reads: {
      executor: 'constant-vus',
      vus: 30,
      duration: '10m',
      exec: 'reads',
    },
    writes: {
      executor: 'constant-vus',
      vus: 15,
      duration: '10m',
      exec: 'writes',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    read_duration: ['p(95)<500', 'p(99)<1000'],
    write_duration: ['p(95)<1000', 'p(99)<2000'],
  },
};

export function setup() {
  return {
    supervisor: login('perf-supervisor@sigsu.local'),
    solicitante: login('perf-solicitante@sigsu.local'),
  };
}

export function reads(data) {
  const headers = auth(data.supervisor);

  let response = http.get(`${BASE_URL}/api/solicitudes`, headers);
  readDuration.add(response.timings.duration);
  check(response, { 'listado 200': (r) => r.status === 200 });

  response = http.get(`${BASE_URL}/api/solicitudes/codigo/SOL-PERF-000001`, headers);
  readDuration.add(response.timings.duration);
  check(response, { 'detalle 200': (r) => r.status === 200 });

  response = http.get(`${BASE_URL}/api/dashboard`, headers);
  readDuration.add(response.timings.duration);
  check(response, { 'dashboard 200': (r) => r.status === 200 });

  sleep(0.5);
}

export function writes(data) {
  const headers = auth(data.solicitante);
  const titulo = `Carga ${__VU}-${__ITER}-${Date.now()}`;
  const body = JSON.stringify({
    titulo,
    descripcion: 'Solicitud generada por la prueba de carga',
    ubicacion: 'Laboratorio de carga',
  });

  let response = http.post(`${BASE_URL}/api/solicitudes`, body, {
    headers: { ...JSON_HEADERS, ...headers.headers },
  });
  writeDuration.add(response.timings.duration);
  check(response, { 'alta 201': (r) => r.status === 201 });

  response = http.post(`${BASE_URL}/api/solicitudes/1/seguimientos`, JSON.stringify({
    contenido: 'Comentario de carga',
    tipo: 'COMENTARIO',
  }), {
    headers: { ...JSON_HEADERS, ...auth(data.supervisor).headers },
  });
  writeDuration.add(response.timings.duration);
  check(response, { 'comentario 201': (r) => r.status === 201 });

  sleep(0.5);
}
