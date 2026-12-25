import { mkdir, mkdtemp, rm, stat, writeFile } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { afterEach, beforeEach, expect, test } from 'vitest'
import { compileContent } from '../../src/content/compile'
import { openCore } from '../../src/core'

let folder: string

beforeEach(async () => {
  folder = await mkdtemp(join(tmpdir(), 'tarot-twin-test-'))
  await mkdir(join(folder, 'content', 'cards'), { recursive: true })
})

afterEach(() => rm(folder, { recursive: true, force: true }))

const theStar = `---
name: The Star
keywords:
  upright: [hope, renewal, quiet trust]
  reversed: [doubt, dimmed hope, guardedness]
---

## Upright

This card invites you to notice where calm has returned.

## Reversed

Reversed, this card invites you to ask
what has made hope feel far away.
`

const authorCard = (file: string, text: string) =>
  writeFile(join(folder, 'content', 'cards', file), text)

const openCoreWithAuthoredCards = async () =>
  openCore({
    dataFolder: join(folder, 'data'),
    content: await compileContent(join(folder, 'content'))
  })

test('an authored Card can be read with its Core Meaning for each Orientation', async () => {
  await authorCard('the-star.md', theStar)
  const core = await openCoreWithAuthoredCards()

  expect(core.getCard('the-star')).toEqual({
    id: 'the-star',
    name: 'The Star',
    coreMeaning: {
      upright: {
        keywords: ['hope', 'renewal', 'quiet trust'],
        text: 'This card invites you to notice where calm has returned.'
      },
      reversed: {
        keywords: ['doubt', 'dimmed hope', 'guardedness'],
        text: 'Reversed, this card invites you to ask what has made hope feel far away.'
      }
    }
  })
})

test('every authored Card is listed by name', async () => {
  await authorCard('the-star.md', theStar)
  await authorCard('eight-of-cups.md', theStar.replace('The Star', 'Eight of Cups'))
  const core = await openCoreWithAuthoredCards()

  expect(core.listCards()).toEqual([
    { id: 'eight-of-cups', name: 'Eight of Cups' },
    { id: 'the-star', name: 'The Star' }
  ])
})

test('asking for a Card that does not exist says which one', async () => {
  const core = await openCoreWithAuthoredCards()

  expect(() => core.getCard('the-comet')).toThrow('There is no Card "the-comet"')
})

test.each([
  ['its header', theStar.replaceAll('---', ''), 'the-star.md: the header between "---" lines is missing'],
  ['a name', theStar.replace('name: The Star\n', ''), 'the-star.md: "name" is missing'],
  ['keywords', theStar.replace(/  reversed: .*\n/, ''), 'the-star.md: "keywords.reversed" is missing'],
  ['a paragraph', theStar.replace(/## Reversed[^]*/, ''), 'the-star.md: "## Reversed" is missing']
])('a Card file without %s stops the build, naming the file', async (_, text, message) => {
  await authorCard('the-star.md', text)

  await expect(compileContent(join(folder, 'content'))).rejects.toThrow(message)
})

test('a Card file saved with Windows line endings reads the same', async () => {
  await authorCard('the-star.md', theStar)
  const saved = (await openCoreWithAuthoredCards()).getCard('the-star')
  await authorCard('the-star.md', theStar.replaceAll('\n', '\r\n'))

  expect((await openCoreWithAuthoredCards()).getCard('the-star')).toEqual(saved)
})

test('the data folder is made on first launch', async () => {
  await openCoreWithAuthoredCards()

  expect((await stat(join(folder, 'data'))).isDirectory()).toBe(true)
})
