import { mkdtemp, rm } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { _electron, test as base, type ElectronApplication, type Page } from '@playwright/test'

/** Launches the real, built app with its own empty data folder. */
export const test = base.extend<{ app: ElectronApplication; page: Page }>({
  app: async ({}, use) => {
    const userData = await mkdtemp(join(tmpdir(), 'tarot-twin-e2e-'))
    const app = await _electron.launch({ args: ['.', `--user-data-dir=${userData}`] })
    await use(app)
    await app.close()
    await rm(userData, { recursive: true, force: true })
  },
  page: async ({ app }, use) => use(await app.firstWindow())
})

export { expect } from '@playwright/test'
