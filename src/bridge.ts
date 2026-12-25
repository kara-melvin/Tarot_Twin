import type { Core } from './core'

/** The Core as the Interface sees it: the same commands and queries, each answered by a promise. */
export type Bridge = {
  [Name in keyof Core]: (...args: Parameters<Core[Name]>) => Promise<ReturnType<Core[Name]>>
}

/** Everything that may cross the bridge. The type check fails if the Core gains a command that is not here. */
const crossing: Record<keyof Core, true> = {
  listCards: true,
  getCard: true
}

export const bridgeCommands = Object.keys(crossing) as (keyof Core)[]

export const channelFor = (command: keyof Core) => `core:${command}`
