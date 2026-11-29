/// <reference types="vitest/config" />
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

// En développement, /api est relayé vers l'API Spring Boot lancée avec ./mvnw (port 8103) :
// le navigateur reste sur une seule origine, comme derrière nginx en Compose.
const cibleApi = process.env.API_PROXY_TARGET ?? 'http://localhost:8103';
const relais = { '/api': { target: cibleApi, changeOrigin: true } };

// La configuration de Vitest vit dans le même fichier pour simplifier le tutoriel.
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: { port: 4313, strictPort: true, proxy: relais },
  preview: { port: 4313, strictPort: true, proxy: relais },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/setup.ts'],
  },
});
