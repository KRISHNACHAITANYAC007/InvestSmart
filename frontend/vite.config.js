import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import { fileURLToPath } from 'node:url'
import { privateMarketOrigin } from './privateMarketOrigin.js'

// https://vite.dev/config/
export default defineConfig(({ mode }) => ({
  // Private runtime must not load the ordinary checkout's .env files.
  ...(mode === 'private-market' ? { envDir: false } : {}),
  plugins: [react(), ...(mode === 'private-market' ? [privateMarketOrigin()] : [])],
  // Pre-bundle the lazy chart dependency before a chart route is opened.
  optimizeDeps: { include: ['lightweight-charts'] },
  server: {
    // Bind IPv4 loopback; private mode redirects IP visits to the approved hostname.
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    ...(mode === 'private-market' ? { fs: { strict: true, allow: [fileURLToPath(new URL('.', import.meta.url))] } } : {}),
  },
}))
