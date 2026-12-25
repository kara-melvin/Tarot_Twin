import { once } from 'node:events'
import { createServer } from 'node:net'
import type { AddressInfo } from 'node:net'
import { expect, test as base } from './app'

/** Something on the network that would notice if the app ever reached for it. */
const test = base.extend<{ outside: { url: string; connections(): number } }>({
  outside: async ({}, use) => {
    let connections = 0
    const server = createServer((socket) => {
      connections++
      socket.end('HTTP/1.1 200 OK\r\nAccess-Control-Allow-Origin: *\r\nContent-Length: 2\r\n\r\nhi')
    })
    server.listen(0, '127.0.0.1')
    await once(server, 'listening')
    const { port } = server.address() as AddressInfo
    await use({ url: `http://127.0.0.1:${port}/`, connections: () => connections })
    server.close()
  }
})

test('opening the app and a Card asks nothing of the network', async ({ app, page }) => {
  const requested: string[] = []
  app.context().on('request', (request) => requested.push(request.url()))
  await page.reload()
  await page.getByRole('button', { name: 'The Star' }).click()
  await expect(page.getByRole('dialog')).toBeVisible()

  expect(requested.length).toBeGreaterThan(0)
  expect(requested.filter((url) => !url.startsWith('app://tarot-twin/'))).toEqual([])
})

test('a request from the Interface never leaves the app', async ({ page, outside }) => {
  const outcome = await page.evaluate(
    (url) => fetch(url).then(() => 'answered', () => 'blocked'),
    outside.url
  )

  expect(outcome).toBe('blocked')
  expect(outside.connections()).toBe(0)
})

test('the Shell blocks requests by itself, without help from the page', async ({
  app,
  page,
  outside
}) => {
  await page.waitForLoadState()
  const outcomes = await app.evaluate(async ({ BrowserWindow, net }, url) => {
    const attempt = (request: Promise<unknown>) => request.then(() => 'answered', () => 'blocked')
    const window = new BrowserWindow({ show: false })
    const socket = `new Promise((resolve) => {
      const socket = new WebSocket(${JSON.stringify(url.replace('http', 'ws'))})
      socket.onclose = () => resolve('closed')
    })`
    const page = await attempt(window.loadURL(url))
    await window.loadURL('about:blank')
    await window.webContents.executeJavaScript(socket)
    window.destroy()
    return { page, shell: await attempt(net.fetch(url)) }
  }, outside.url)

  expect(outcomes).toEqual({ page: 'blocked', shell: 'blocked' })
  expect(outside.connections()).toBe(0)
})

test('the app window cannot be sent anywhere else or open another', async ({
  app,
  page,
  outside
}) => {
  await expect(page.getByRole('button', { name: 'The Star' })).toBeVisible()
  await page.evaluate((url) => {
    window.open(url)
    location.href = url
  }, outside.url)
  // Asked of the windows themselves: Playwright's page keeps waiting for the refused navigation.
  const windows = await app.evaluate(async ({ BrowserWindow }) => {
    await new Promise((resolve) => setTimeout(resolve, 500))
    return Promise.all(
      BrowserWindow.getAllWindows().map(async ({ webContents }) => ({
        url: webContents.getURL(),
        cards: await webContents.executeJavaScript(`document.querySelectorAll('.card').length`)
      }))
    )
  })

  expect(windows).toEqual([{ url: 'app://tarot-twin/index.html', cards: 3 }])
  expect(outside.connections()).toBe(0)
})

test('the Interface has no files or Node, only the bridge', async ({ page }) => {
  const reachable = await page.evaluate(() => ({
    node: ['require', 'process', 'module', 'Buffer'].filter((name) => name in globalThis),
    bridge: Object.keys((globalThis as unknown as { tarotTwin: object }).tarotTwin).sort()
  }))

  expect(reachable).toEqual({ node: [], bridge: ['getCard', 'listCards'] })
})
