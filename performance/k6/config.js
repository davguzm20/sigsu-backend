import http from 'k6/http';

export const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
export const PASSWORD = 'secreta123';
export const JSON_HEADERS = { 'Content-Type': 'application/json' };

export function login(correo) {
  const response = http.post(`${BASE_URL}/api/auth/login`, JSON.stringify({
    correo,
    contrasena: PASSWORD,
  }), { headers: JSON_HEADERS });

  return response.json('token');
}

export function auth(token) {
  return { headers: { Authorization: `Bearer ${token}` } };
}
