import { useEffect, useRef, useState, type MouseEvent } from 'react'
import type { Card, CardSummary } from '../core'
import { CardSheet } from './CardSheet'
import { core } from './core'
import { Sky } from './Sky'

export function App() {
  const [cards, setCards] = useState<CardSummary[]>([])
  const [open, setOpen] = useState<{ card: Card; from: HTMLElement } | null>(null)
  const latestClick = useRef('')

  useEffect(() => {
    core.listCards().then(setCards)
  }, [])

  const openCard = async (id: string, event: MouseEvent<HTMLElement>) => {
    const from = event.currentTarget
    latestClick.current = id
    const card = await core.getCard(id)
    if (latestClick.current === id) setOpen({ card, from })
  }

  const closeSheet = () => {
    open?.from.focus()
    setOpen(null)
  }

  return (
    <>
      <Sky />
      <div className="screen">
        <header className="menu">Tarot Twin</header>
        <main className="stage">
          <ul className="card-row">
            {cards.map(({ id, name }) => (
              <li key={id}>
                <button
                  className="card"
                  data-selected={open?.card.id === id || undefined}
                  onClick={(event) => openCard(id, event)}
                >
                  <span className="card-picture" />
                  <span className="card-name">{name}</span>
                </button>
              </li>
            ))}
          </ul>
          {open && (
            <CardSheet key={open.card.id} card={open.card} from={open.from} onClose={closeSheet} />
          )}
        </main>
      </div>
    </>
  )
}
