import { join } from 'node:path'
import type { Plugin } from 'vite'
import { compileContent } from './compile'

const moduleId = 'virtual:content'
const resolvedId = `\0${moduleId}`

/** Compiles the authored files at build time and offers them to the app as `virtual:content`. */
export function contentPlugin(folder: string): Plugin {
  return {
    name: 'tarot-twin-content',
    resolveId: (id) => (id === moduleId ? resolvedId : undefined),
    async load(id) {
      if (id !== resolvedId) return
      const content = await compileContent(folder)
      for (const card of content.cards) this.addWatchFile(join(folder, 'cards', `${card.id}.md`))
      return `export default ${JSON.stringify(content)}`
    }
  }
}
