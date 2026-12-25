import { app, session } from 'electron'

/**
 * Keeps the promise that the app never connects to the internet (ADR-0002).
 * `devServerUrl` is the one exception, and an installed app never has it.
 */
export function blockTheNetwork(devServerUrl: string | undefined): void {
  // Name lookups do not pass through the request filter below, so they are refused on their own.
  app.commandLine.appendSwitch('host-resolver-rules', 'MAP * ~NOTFOUND, EXCLUDE localhost')

  const devHost = devServerUrl && new URL(devServerUrl).host
  const isOurs = (url: string) => {
    const { protocol, host } = new URL(url)
    return protocol === 'app:' || protocol === 'devtools:' || (!!devHost && host === devHost)
  }

  app.on('session-created', (created) => {
    created.webRequest.onBeforeRequest(({ url }, answer) => answer({ cancel: !isOurs(url) }))
  })

  app.on('web-contents-created', (_event, contents) => {
    contents.setWindowOpenHandler(() => ({ action: 'deny' }))
    contents.on('will-navigate', (event) => {
      if (!isOurs(event.url)) event.preventDefault()
    })
    contents.setWebRTCIPHandlingPolicy('disable_non_proxied_udp')
  })

  // The spelling checker would download its dictionaries.
  app.whenReady().then(() => session.defaultSession.setSpellCheckerEnabled(false))
}
