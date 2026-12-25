import { contextBridge, ipcRenderer } from 'electron'
import { bridgeCommands, channelFor } from '../bridge'

contextBridge.exposeInMainWorld(
  'tarotTwin',
  Object.fromEntries(
    bridgeCommands.map((command) => [
      command,
      (...args: unknown[]) => ipcRenderer.invoke(channelFor(command), ...args)
    ])
  )
)
