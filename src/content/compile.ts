import { readdir, readFile } from 'node:fs/promises'
import { basename, join } from 'node:path'
import { parse } from 'yaml'
import type { Card, Content } from '../core/content'

/** Turns the authored files in `folder` into the content bundled with the app. Runs at build time only. */
export async function compileContent(folder: string): Promise<Content> {
  const cardsFolder = join(folder, 'cards')
  const files = (await readdir(cardsFolder)).filter((file) => file.endsWith('.md')).sort()
  const cards = await Promise.all(
    files.map(async (file) => parseCard(file, await readFile(join(cardsFolder, file), 'utf8')))
  )
  return { cards }
}

function parseCard(file: string, source: string): Card {
  const required = <T>(value: T, part: string): NonNullable<T> => {
    if (!value) throw new Error(`${file}: ${part} is missing`)
    return value
  }

  const [, header, body = ''] =
    /^---\n(.*?)\n---\n(.*)$/s.exec(source.replaceAll('\r\n', '\n')) ?? []
  const { name, keywords } = parse(required(header, 'the header between "---" lines'))
  const sections = readSections(body)
  return {
    id: basename(file, '.md'),
    name: required(name, '"name"'),
    coreMeaning: {
      upright: {
        keywords: required(keywords?.upright, '"keywords.upright"'),
        text: required(sections.get('Upright'), '"## Upright"')
      },
      reversed: {
        keywords: required(keywords?.reversed, '"keywords.reversed"'),
        text: required(sections.get('Reversed'), '"## Reversed"')
      }
    }
  }
}

/** Splits a body into its `## Title` sections, joining each paragraph's wrapped lines. */
function readSections(body: string): Map<string, string> {
  const sections = body.split(/^## +/m).slice(1)
  return new Map(
    sections.map((section) => {
      const [title = '', ...lines] = section.split('\n')
      return [title.trim(), lines.join('\n').trim().replace(/\s*\n\s*/g, ' ')]
    })
  )
}
