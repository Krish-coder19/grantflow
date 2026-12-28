/*
 * ======================================================================
 * FILE: client.js
 * The single Axios HTTP client used by every page to call the backend.
 * - baseURL "/api": in development Vite forwards /api to http://localhost:8080.
 * - Request interceptor: adds "Authorization: Bearer <token>" from localStorage.
 * - Response interceptor: on 401 (token missing/expired/revoked) clears the token and
 *   sends the user to /login.
 * Usage in pages: const { data } = await api.get('/applications');
 * ======================================================================
 */
import axios from 'axios';

// All requests go to /api (proxied to the backend by Vite in development).
// Axios instance with the /api base URL.
const api = axios.create({ baseURL: '/api' });

// Runs before every request: attach the JWT if we have one.
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('gf_token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

// Runs after every response: handle "not logged in" globally.
api.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401 && !err.config.url.startsWith('/auth/')) {
      localStorage.removeItem('gf_token');
      if (window.location.pathname !== '/login') window.location.assign('/login');
    }
    return Promise.reject(err);
  }
);

/** Turns a backend ApiError into { message, details[] } for display (NFR-009). */
// Turns any Axios error into { message, details[] } for <ErrorBox/>, using the backend's
// ApiError JSON when available.
export function errorOf(err) {
  const data = err?.response?.data;
  if (data?.message) return { message: data.message, details: data.details || [] };
  if (err?.message === 'Network Error') {
    return { message: 'Cannot reach the GrantFlow server. Is the backend running?', details: [] };
  }
  return { message: 'Something went wrong. Please try again.', details: [] };
}

/** Builds a link that opens a protected file download in a new tab. */
// Builds a download link with ?access_token=... because a link opened in a new tab
// cannot send the Authorization header (JwtAuthFilter accepts this for /download only).
export function downloadUrl(path) {
  const token = localStorage.getItem('gf_token');
  return `/api${path}?access_token=${encodeURIComponent(token || '')}`;
}

export default api;
