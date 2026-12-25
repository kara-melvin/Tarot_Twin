import type { Bridge } from '../bridge'

declare global {
  interface Window {
    tarotTwin: Bridge
  }
}

/** The Interface's only way to the Core. */
export const core = window.tarotTwin
