import { mkdirSync } from 'node:fs'
import type { Card, Content } from './content'

export type { Card, Content, CoreMeaning, Orientation } from './content'

export type CardSummary = Pick<Card, 'id' | 'name'>

/** The one way into the app's rules and data. Knows nothing of Electron or the screen. */
export interface Core {
  listCards(): CardSummary[]
  getCard(id: string): Card
}

export interface CoreOptions {
  /** Where everything the person makes is kept. Created if it is not there yet. */
  dataFolder: string
  content: Content
}

export function openCore({ dataFolder, content }: CoreOptions): Core {
  mkdirSync(dataFolder, { recursive: true })
  const cards = new Map(content.cards.map((card) => [card.id, card]))

  return {
    listCards: () => content.cards.map(({ id, name }) => ({ id, name })),
    getCard: (id) => {
      const card = cards.get(id)
      if (!card) throw new Error(`There is no Card "${id}"`)
      return card
    }
  }
}
