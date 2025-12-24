import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    host: '0.0.0.0',    // 👈 关键！允许外部访问
    proxy: {
      '/api': {
        // target: 'http://localhost:7070',
        target: 'http://192.168.0.105:7070',
        changeOrigin: true,
        rewrite: (path) => path,
        secure: false,
        ws: true
      }
    }
  }
})

