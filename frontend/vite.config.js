import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: {
    // the backend only allows port 3000 (CORS)
    port: 3000,
    strictPort: true,
    // wait until a file is saved completely
    watch: { awaitWriteFinish: { stabilityThreshold: 100, pollInterval: 20 } },
  },
})
