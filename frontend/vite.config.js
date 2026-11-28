import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: { port: 5173, strictPort: true },
  worker: { format: 'es' },
  // The Monaco editor is large, but it is only loaded on the editor pages.
  build: { chunkSizeWarningLimit: 6000 },
})
