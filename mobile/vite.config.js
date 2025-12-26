import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [uni()],
  server: {
    port: 8080,
    host: '0.0.0.0', // 允许外部访问
    open: true,
    proxy: {
      '/api': {
        target: 'http://192.168.0.105:7070',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '/api'),
        // 排除静态资源文件，不代理
        bypass(req) {
          const url = req.url || ''
          // 如果是静态资源文件（包含文件扩展名），不代理，返回原始 URL
          if (/\.(js|css|vue|json|png|jpg|jpeg|gif|svg|ico|woff|woff2|ttf|eot|map)(\?.*)?$/i.test(url)) {
            // 返回原始 URL，让 Vite 处理，不进行代理
            return url
          }
          // 其他请求正常代理
          return null
        }
      }
    }
  }
})

