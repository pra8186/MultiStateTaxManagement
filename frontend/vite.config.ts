/// <reference types="vitest" />
import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'node:path';

// Frontend dev server runs on port 5173. The backend's CORS allowlist (in
// backend/src/main/resources/application.properties via APP_CORS_ALLOWED_ORIGINS)
// must include http://localhost:5173 when using a cross-origin VITE_API_BASE_URL.
const FRONTEND_PORT = 5173;

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, path.resolve(__dirname, '..'), '');
  const backendPort = env.APP_PORT || env.BACKEND_SERVICE_PORT || '8080';
  const apiProxyTarget = `http://127.0.0.1:${backendPort}`;

  const apiProxy = {
    '/api': {
      target: apiProxyTarget,
      changeOrigin: true,
    },
  };

  return {
    plugins: [react()],
    envDir: '..',
    resolve: {
      alias: {
        '@': path.resolve(__dirname, './src'),
      },
    },
    server: {
      port: FRONTEND_PORT,
      strictPort: true,
      proxy: apiProxy,
    },
    preview: {
      port: FRONTEND_PORT,
      proxy: apiProxy,
    },
    test: {
      globals: true,
      environment: 'jsdom',
      setupFiles: './vitest.setup.ts',
    },
  };
});
