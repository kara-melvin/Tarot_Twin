import { readFile } from 'node:fs/promises'
import { extname, join, relative, isAbsolute } from 'node:path'
import { protocol } from 'electron'

const scheme = 'app'
export const interfaceUrl = `${scheme}://tarot-twin/index.html`

const mimeTypes: Record<string, string> = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.txt': 'text/plain; charset=utf-8',
  '.woff2': 'font/woff2'
}

const securityPolicy = [
  "default-src 'none'",
  "script-src 'self'",
  "style-src 'self'",
  "font-src 'self'",
  "img-src 'self'",
  "base-uri 'none'",
  "form-action 'none'"
].join('; ')

/** Must run before the app is ready. */
export function registerInterfaceScheme(): void {
  protocol.registerSchemesAsPrivileged([{ scheme, privileges: { standard: true, secure: true } }])
}

/** Serves the built Interface, and nothing outside its folder, at `app://tarot-twin/`. */
export function serveInterfaceFrom(folder: string): void {
  protocol.handle(scheme, async (request) => {
    const file = join(folder, decodeURIComponent(new URL(request.url).pathname))
    const inside = relative(folder, file)
    if (inside.startsWith('..') || isAbsolute(inside)) return new Response(null, { status: 403 })
    try {
      return new Response(new Uint8Array(await readFile(file)), {
        headers: {
          'Content-Type': mimeTypes[extname(file)] ?? 'application/octet-stream',
          'Content-Security-Policy': securityPolicy
        }
      })
    } catch {
      return new Response(null, { status: 404 })
    }
  })
}
