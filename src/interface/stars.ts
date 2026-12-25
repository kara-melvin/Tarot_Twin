interface Star {
  /** Place on the sky, as a fraction of its width and height. */
  x: number
  y: number
  size: number
  brightness: number
  /** Seconds to rise from the bottom of the sky to the top. */
  crossing: number
  /** Milliseconds to fade out and in again; a steady star has none. */
  twinkle?: { period: number; phase: number }
}

const skyPerStar = 11_000

const between = (low: number, high: number) => low + Math.random() * (high - low)

function pickSize(): number {
  const pick = Math.random()
  if (pick < 0.6) return 1
  return pick < 0.9 ? 1.6 : 2.3
}

export function createStars(width: number, height: number): Star[] {
  return Array.from({ length: Math.round((width * height) / skyPerStar) }, () => ({
    x: Math.random(),
    y: Math.random(),
    size: pickSize(),
    brightness: between(0.25, 0.8),
    crossing: between(70, 150),
    twinkle:
      Math.random() < 0.2
        ? { period: between(4000, 9000), phase: between(0, 2 * Math.PI) }
        : undefined
  }))
}

export function driftStars(stars: Star[], seconds: number): void {
  for (const star of stars) {
    star.y -= seconds / star.crossing
    if (star.y < -0.01) {
      star.y = 1.01
      star.x = Math.random()
    }
  }
}

interface Drawing {
  width: number
  height: number
  color: string
  now: number
  twinkling: boolean
}

export function drawStars(
  context: CanvasRenderingContext2D,
  stars: Star[],
  { width, height, color, now, twinkling }: Drawing
): void {
  context.fillStyle = color
  for (const { x, y, size, brightness, twinkle } of stars) {
    const fade =
      twinkling && twinkle
        ? 0.55 + 0.45 * Math.sin((now / twinkle.period) * 2 * Math.PI + twinkle.phase)
        : 1
    context.globalAlpha = brightness * fade
    context.beginPath()
    context.arc(x * width, y * height, size / 2 + 0.3, 0, 2 * Math.PI)
    context.fill()
  }
}
