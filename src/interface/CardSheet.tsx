import { useId, useLayoutEffect, useRef } from 'react'
import type { Card, CoreMeaning } from '../core'
import { prefersReducedMotion } from './motion'
import { PaperGrain } from './PaperGrain'

interface CardSheetProps {
  card: Card
  /** The Card on the sky that the sheet lies over, grows out of and shrinks back into. */
  from: HTMLElement
  onClose(): void
}

const besideCard = 16
const edgeGap = 8

export function CardSheet({ card, from, onClose }: CardSheetProps) {
  const sheet = useRef<HTMLElement>(null)
  const closing = useRef(false)
  const titleId = useId()

  useLayoutEffect(() => {
    const element = sheet.current!
    placeOver(element, from)
    element.focus({ preventScroll: true })
    const animation = grow(element)
    const placeAgain = () => placeOver(element, from)
    window.addEventListener('resize', placeAgain)
    return () => {
      animation?.cancel()
      window.removeEventListener('resize', placeAgain)
    }
  }, [from])

  const close = () => {
    if (closing.current) return
    closing.current = true
    const animation = shrink(sheet.current!)
    if (animation) animation.onfinish = onClose
    else onClose()
  }

  return (
    <section ref={sheet} className="sheet" role="dialog" aria-labelledby={titleId} tabIndex={-1}>
      <PaperGrain />
      <div className="sheet-content">
        <button className="sheet-close" aria-label="Close" onClick={close}>
          ×
        </button>
        <h2 id={titleId} className="sheet-title">
          {card.name}
        </h2>
        <div className="sheet-body">
          <h3 className="lens-name">Core Meaning</h3>
          <OrientationMeaning name="Upright" meaning={card.coreMeaning.upright} />
          <OrientationMeaning name="Reversed" meaning={card.coreMeaning.reversed} />
        </div>
      </div>
    </section>
  )
}

function OrientationMeaning({ name, meaning }: { name: string; meaning: CoreMeaning }) {
  const nameId = useId()
  return (
    <section aria-labelledby={nameId}>
      <h4 id={nameId} className="orientation">
        {name}
      </h4>
      <p className="keywords">{meaning.keywords.join(' · ')}</p>
      <p>{meaning.text}</p>
    </section>
  )
}

/** Lays the sheet over its Card, kept within the sides of the stage. */
function placeOver(sheet: HTMLElement, card: HTMLElement): void {
  const stage = sheet.offsetParent!.getBoundingClientRect()
  const over = card.getBoundingClientRect()
  const centered = over.left + over.width / 2 - stage.left - sheet.offsetWidth / 2
  const furthestRight = stage.width - sheet.offsetWidth - edgeGap
  const left = Math.max(edgeGap, Math.min(centered, furthestRight))
  const top = over.top - stage.top + besideCard
  sheet.style.left = `${left}px`
  sheet.style.top = `${top}px`
  sheet.style.transformOrigin = `${over.left + over.width / 2 - stage.left - left}px ${over.height / 2 - besideCard}px`
}

const small = { transform: 'scale(0.03)', opacity: 0.2 }
const full = { transform: 'scale(1)', opacity: 1 }

function grow(sheet: HTMLElement): Animation | undefined {
  if (prefersReducedMotion().matches) return
  return sheet.animate([small, full], { duration: 280, easing: 'cubic-bezier(.16,.9,.25,1)' })
}

function shrink(sheet: HTMLElement): Animation | undefined {
  if (prefersReducedMotion().matches) return
  return sheet.animate([full, small], {
    duration: 190,
    easing: 'cubic-bezier(.5,0,.9,.4)',
    fill: 'forwards'
  })
}
