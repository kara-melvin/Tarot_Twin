import { useId } from 'react'

/** The faint fibres in a sheet of paper. */
export function PaperGrain() {
  const filterId = useId()
  return (
    <svg className="paper-grain" aria-hidden="true">
      <filter id={filterId}>
        <feTurbulence type="fractalNoise" baseFrequency="0.035 0.6" numOctaves={3} seed={7} />
        <feColorMatrix values="0 0 0 0 0.62  0 0 0 0 0.5  0 0 0 0 0.32  0 0 0 0.55 0" />
      </filter>
      <rect width="100%" height="100%" filter={`url(#${filterId})`} />
    </svg>
  )
}
