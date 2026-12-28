import { expect, test } from '@playwright/test'
import { readSnapshotFixtureRaw } from '../src/test/fixtures'
import { FIXED_TIME, collectConsoleErrors, mockSnapshot } from './fixtures'

test('smoke: root loads app, snapshot JSON and APK button', async ({ page }) => {
  await page.clock.setFixedTime(FIXED_TIME)
  await mockSnapshot(page, readSnapshotFixtureRaw())
  const errors = collectConsoleErrors(page)
  await page.goto('/modo-alerta/')
  await expect(page.getByRole('heading', { name: 'MODO ALERTA' })).toBeVisible()
  await expect(page.getByText('LIVE')).toBeVisible()
  await expect(page.getByRole('link', { name: /DESCARGAR APK/ })).toHaveAttribute(
    'href',
    'https://github.com/miravosqueinteresante/modo-alerta/releases/latest/download/app-release.apk',
  )
  const snapshot = await page.evaluate(async () => {
    const res = await fetch('/modo-alerta/snapshot.json?v=smoke')
    return { status: res.status, body: await res.json() }
  })
  expect(snapshot.status).toBe(200)
  expect(snapshot.body.schema_version).toBe(1)
  expect(errors).toEqual([])
})
