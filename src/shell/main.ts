import { join } from 'node:path'
import { app, BrowserWindow, ipcMain, Menu } from 'electron'
import content from 'virtual:content'
import { bridgeCommands, channelFor } from '../bridge'
import { openCore, type Core } from '../core'
import { interfaceUrl, registerInterfaceScheme, serveInterfaceFrom } from './interface-files'
import { blockTheNetwork } from './no-network'

/** Set only by `npm run dev`; an installed app ignores it. */
const devServerUrl = app.isPackaged ? undefined : process.env.ELECTRON_RENDERER_URL

registerInterfaceScheme()
blockTheNetwork(devServerUrl)

app.whenReady().then(() => {
  const core = openCore({ dataFolder: join(app.getPath('userData'), 'data'), content })
  answerTheBridgeWith(core)
  serveInterfaceFrom(join(import.meta.dirname, '../renderer'))
  // Electron's default menu links to its website.
  if (!devServerUrl) Menu.setApplicationMenu(null)
  openWindow()
})

app.on('window-all-closed', () => app.quit())

function answerTheBridgeWith(core: Core): void {
  for (const command of bridgeCommands) {
    const run = core[command] as (...args: unknown[]) => unknown
    ipcMain.handle(channelFor(command), (_event, ...args) => run(...args))
  }
}

function openWindow(): void {
  const window = new BrowserWindow({
    width: 1360,
    height: 900,
    minWidth: 800,
    minHeight: 600,
    show: false,
    // The sky, so that no white shows while the window opens or resizes. Same value as --color-sky.
    backgroundColor: '#17120f',
    webPreferences: {
      preload: join(import.meta.dirname, '../preload/preload.cjs'),
      sandbox: true,
      contextIsolation: true,
      nodeIntegration: false
    }
  })
  window.once('ready-to-show', () => window.show())
  window.loadURL(devServerUrl ?? interfaceUrl)
}
