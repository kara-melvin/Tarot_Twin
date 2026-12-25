import { expect, test } from './app'

test('the app opens and shows a Card', async ({ page }) => {
  for (const name of ['The Star', 'Eight of Cups', 'Queen of Wands']) {
    await expect(page.getByRole('button', { name })).toBeVisible()
  }

  await page.getByRole('button', { name: 'The Star' }).click()

  const sheet = page.getByRole('dialog', { name: 'The Star' })
  const upright = sheet.getByRole('region', { name: 'Upright' })
  await expect(upright).toContainText('hope · renewal · quiet trust')
  await expect(upright).toContainText('This card invites you to notice where calm has returned')
  const reversed = sheet.getByRole('region', { name: 'Reversed' })
  await expect(reversed).toContainText('doubt · weariness · guarded hope')
  await expect(reversed).toContainText('look gently at where hope has worn thin')
})

test('only the × closes a Card, and another Card takes its place', async ({ page }) => {
  await page.getByRole('button', { name: 'Eight of Cups' }).click()
  const eightOfCups = page.getByRole('dialog', { name: 'Eight of Cups' })
  await expect(eightOfCups).toBeVisible()

  await page.keyboard.press('Escape')
  await page.mouse.click(5, 500)
  await expect(eightOfCups).toBeVisible()

  await page.getByRole('button', { name: 'The Star' }).click()
  await expect(page.getByRole('dialog', { name: 'The Star' })).toBeVisible()
  await expect(eightOfCups).toBeHidden()

  await page.getByRole('button', { name: 'Close' }).click()
  await expect(page.getByRole('dialog')).toBeHidden()
})

test('an open Card stays in view when the window is made smaller', async ({ app, page }) => {
  await page.getByRole('button', { name: 'The Star' }).click()
  const sheet = page.getByRole('dialog', { name: 'The Star' })
  await expect(sheet).toBeVisible()

  // Narrow enough that The Star moves down to a second row.
  await app.evaluate(({ BrowserWindow }) => {
    const [window] = BrowserWindow.getAllWindows()
    window!.setMinimumSize(0, 0)
    window!.setSize(600, 700)
  })

  await expect
    .poll(async () => {
      const box = (await sheet.boundingBox())!
      return box.x >= 0 && box.x + box.width <= 600
    })
    .toBe(true)
})
