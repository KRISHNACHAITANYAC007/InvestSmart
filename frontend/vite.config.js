import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import { fileURLToPath } from 'node:url'

// https://vite.dev/config/
export default defineConfig(({ mode }) => ({
  // Private runtime must not load the ordinary checkout's .env files.
  ...(mode === 'private-market' ? { envDir: false } : {}),
  plugins: [react()],
  // Pre-bundle the lazy chart dependency before a chart route is opened.
  optimizeDeps: { include: ['lightweight-charts'] },
  server: {
    // Bind IPv4 loopback explicitly so emailed 127.0.0.1 links work as well as localhost.
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    ...(mode === 'private-market' ? { fs: { strict: true, allow: [fileURLToPath(new URL('.', import.meta.url))] } } : {}),
  },
}))
