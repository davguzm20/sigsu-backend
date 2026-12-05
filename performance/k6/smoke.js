import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend } from 'k6/metrics';
import { BASE_URL, auth, login } from './config.js';

const readDuration = new Trend('read_duration');

export const options = {
  vus: 1,
  duration: '30s',
  thresholds: {
    http_req_failed: ['rate<0.01'],
    read_duration: ['p(95)<500'],
  },
};

export function setup() {
  return {
    supervisor: login('perf-supervisor@sigsu.local'),
    solicitante: login('perf-solicitante@sigsu.local'),
  };
}

export default function (data) {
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

  response = http.get(`${BASE_URL}/api/notificaciones`, headers);
  readDuration.add(response.timings.duration);
  check(response, { 'notificaciones 200': (r) => r.status === 200 });

  sleep(1);
}
