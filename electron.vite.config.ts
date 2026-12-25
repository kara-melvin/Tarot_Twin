import { resolve } from 'node:path'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'electron-vite'
import { contentPlugin } from './src/content/vite-plugin'

export default defineConfig({
  main: {
    plugins: [contentPlugin(resolve('content'))],
    build: { rollupOptions: { input: { main: resolve('src/shell/main.ts') } } }
  },
  preload: {
    build: {
      rollupOptions: {
        input: { preload: resolve('src/shell/preload.ts') },
        // A sandboxed preload script has to be CommonJS.
        output: { format: 'cjs', entryFileNames: '[name].cjs' }
      }
    }
  },
  renderer: {
    root: resolve('src/interface'),
    plugins: [react()],
    build: {
      // Everything stays a file of its own, so the page's security policy can refuse inline data.
      assetsInlineLimit: 0,
      rollupOptions: { input: resolve('src/interface/index.html') }
    }
  }
})
