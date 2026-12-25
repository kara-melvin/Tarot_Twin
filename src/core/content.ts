/** The app's own written content, as the build compiles it from the files in `content/`. */

export type Orientation = 'upright' | 'reversed'

export interface CoreMeaning {
  keywords: string[]
  text: string
}

export interface Card {
  /** Stable: saved Readings will refer to Cards by it. */
  id: string
  name: string
  coreMeaning: Record<Orientation, CoreMeaning>
}

export interface Content {
  cards: Card[]
}
