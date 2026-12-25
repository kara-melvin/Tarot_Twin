import { useEffect, useRef } from 'react'
import { prefersReducedMotion } from './motion'
import { createStars, drawStars, driftStars } from './stars'

/** The dark sky behind every screen: grain, slowly rising stars, and corners darkened like lamplight. */
export function Sky() {
  const canvas = useRef<HTMLCanvasElement>(null)
  useEffect(() => animateStars(canvas.current!), [])

  return (
    <div className="sky" aria-hidden="true">
      <svg className="sky-grain">
        <filter id="sky-grain">
          <feTurbulence type="fractalNoise" baseFrequency="0.9" numOctaves={2} stitchTiles="stitch" />
          <feColorMatrix values="0 0 0 0 0.9  0 0 0 0 0.82  0 0 0 0 0.68  0 0 0 0.9 0" />
        </filter>
        <rect width="100%" height="100%" filter="url(#sky-grain)" />
      </svg>
      <canvas ref={canvas} className="sky-stars" />
      <div className="sky-corners" />
    </div>
  )
}

function animateStars(canvas: HTMLCanvasElement): () => void {
  const context = canvas.getContext('2d')!
  const color = getComputedStyle(canvas).color
  const reducedMotion = prefersReducedMotion()
  let stars = createStars(0, 0)
  let frame = 0
  let last = 0

  const draw = (now: number) => {
    const { clientWidth: width, clientHeight: height } = canvas
    const twinkling = !reducedMotion.matches
    if (twinkling) driftStars(stars, last ? Math.min(0.1, (now - last) / 1000) : 0)
    last = now
    context.clearRect(0, 0, width, height)
    drawStars(context, stars, { width, height, color, now, twinkling })
    if (twinkling) frame = requestAnimationFrame(draw)
  }

  const restart = () => {
    cancelAnimationFrame(frame)
    last = 0
    frame = requestAnimationFrame(draw)
  }

  const resize = new ResizeObserver(() => {
    const scale = window.devicePixelRatio
    canvas.width = Math.round(canvas.clientWidth * scale)
    canvas.height = Math.round(canvas.clientHeight * scale)
    context.setTransform(scale, 0, 0, scale, 0, 0)
    stars = createStars(canvas.clientWidth, canvas.clientHeight)
    restart()
  })
  resize.observe(canvas)
  reducedMotion.addEventListener('change', restart)

  return () => {
    cancelAnimationFrame(frame)
    resize.disconnect()
    reducedMotion.removeEventListener('change', restart)
  }
}
