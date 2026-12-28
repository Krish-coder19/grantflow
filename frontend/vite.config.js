/*
 * ======================================================================
 * FILE: vite.config.js
 * Vite configuration (frontend build tool / dev server).
 * - plugin-react: JSX support and fast refresh.
 * - Dev server on port 5173; requests to /api are proxied to the Spring Boot backend on
 *   http://localhost:8080, so the browser sees one origin and there are no CORS issues.
 * ======================================================================
 */
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The dev server forwards /api calls to the Spring Boot backend on port 8080.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
});
