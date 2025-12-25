import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  server: {
    host: '0.0.0.0',    // 👈 关键！允许外部访问
    port: 3000,
    proxy: {
      '/api': {
        // target: 'http://localhost:7070',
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

