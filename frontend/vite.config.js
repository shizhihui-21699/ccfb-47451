import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 开发：npm run dev → http://localhost:5173，/api 代理到后端 8088
// 构建：产物直接输出到 Spring Boot 静态资源目录，打进同一个 jar
export default defineConfig({
  plugins: [vue()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8088',
        changeOrigin: true
      }
    }
  },
  build: {
    outDir: '../src/main/resources/static',
    emptyOutDir: true,
    chunkSizeWarningLimit: 2500
  }
})
