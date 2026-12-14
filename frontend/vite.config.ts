import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'
import { fileURLToPath } from 'node:url'

// Las fixtures compartidas viven fuera de frontend/ (../shared/fixtures).
const fixtures = fileURLToPath(new URL('../shared/fixtures', import.meta.url))
// Igual con los ejemplos de la demo (../shared/examples): los usa también una prueba del backend.
const examples = fileURLToPath(new URL('../shared/examples', import.meta.url))

export default defineConfig({
  plugins: [react()],
  resolve: { alias: { '@fixtures': fixtures, '@examples': examples } },
  server: {
    fs: { allow: ['..'] },
    // En desarrollo, /api llega al backend de Spring Boot (mvn spring-boot:run).
    proxy: { '/api': 'http://localhost:8080' },
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test-setup.ts'],
  },
})
