/// <reference types="vitest" />
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'node:path';

// Frontend dev server runs on port 5173. The backend's CORS allowlist (in
// backend/src/main/resources/application.properties via APP_CORS_ALLOWED_ORIGINS)
// must include http://localhost:5173. Override with PORT env var if needed.
const FRONTEND_PORT = 5173;

export default defineConfig({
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
  },
  preview: {
    port: FRONTEND_PORT,
  },
  test: {
    globals: true,
    environment: 'jsdom',
    setupFiles: './vitest.setup.ts',
  },
});