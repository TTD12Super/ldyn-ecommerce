import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: { proxy: { '/api': { target: process.env.LDYN_BACKEND_URL ?? 'http://localhost:8080' } } },
})
