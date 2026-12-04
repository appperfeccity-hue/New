import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import { fileURLToPath } from 'node:url';

// The shared library is consumed from source so that `npm run dev` needs no prior build step.
export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: [
      { find: /^@wallcraft\/babylon-core\/pure$/, replacement: fileURLToPath(new URL('../babylon/babylon-core/src/pure.ts', import.meta.url)) },
      { find: /^@wallcraft\/babylon-core$/, replacement: fileURLToPath(new URL('../babylon/babylon-core/src/index.ts', import.meta.url)) },
    ],
  },
  server: {
    port: 5173,
    proxy: { '/api': 'http://localhost:8080', '/actuator': 'http://localhost:8080' },
  },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 6000,
  },
});
