import { expect, test } from '@playwright/test'
import { readSnapshotFixtureRaw } from '../src/test/fixtures'
import { FIXED_TIME, collectConsoleErrors, mockSnapshot } from './fixtures'

test.beforeEach(async ({ page }) => {
  await page.clock.setFixedTime(FIXED_TIME)
  await mockSnapshot(page, readSnapshotFixtureRaw())
})

test('root loads app, dials, APK button, snapshot JSON and manifest', async ({ page }) => {
  const errors = collectConsoleErrors(page)
  await page.goto('/modo-alerta/')
  await expect(page.getByRole('heading', { name: 'MODO ALERTA' })).toBeVisible()
  await expect(page.getByText('LIVE')).toBeVisible()
  await expect(page.getByText('ALERTA Y CENTRO DE CRISIS')).toBeVisible()
  await expect(page.getByText('AVISO DMH VIGENTE · 27/12/2026')).toBeVisible()
  await expect(page.getByText('Lluvias con tormentas')).toBeVisible()
  await expect(
    page.getByRole('link', { name: 'Llamar al 911, Policía Nacional' }),
  ).toHaveAttribute('href', 'tel:911')

  const apk = page.getByRole('link', { name: /DESCARGAR APK/ })
  await expect(apk).toHaveAttribute(
    'href',
    'https://github.com/miravosqueinteresante/modo-alerta/releases/latest/download/app-release.apk',
  )
  await expect(apk).toHaveAttribute('target', '_blank')

  const snapshotResponse = await page.evaluate(async () => {
    const res = await fetch('/modo-alerta/snapshot.json?v=e2e')
    return {
      status: res.status,
      contentType: res.headers.get('content-type'),
      body: await res.json(),
    }
  })
  expect(snapshotResponse.status).toBe(200)
  expect(snapshotResponse.contentType).toContain('application/json')
  expect(snapshotResponse.body.schema_version).toBe(1)
  expect(await page.locator('meta[http-equiv="Content-Security-Policy"]').count()).toBe(1)

  const manifest = await page.evaluate(async () => {
    const res = await fetch('/modo-alerta/manifest.webmanifest')
    return { status: res.status, body: await res.json() }
  })
  expect(manifest.status).toBe(200)
  expect(manifest.body.name).toBe('Modo Alerta')
  expect(manifest.body.start_url).toBe('/modo-alerta/')
  expect(manifest.body.icons).toHaveLength(3)
  for (const icon of manifest.body.icons) {
    const status = await page.evaluate(async (src) => {
      const res = await fetch(`/modo-alerta/${src}`)
      return res.status
    }, icon.src)
    expect(status).toBe(200)
  }
  expect(errors).toEqual([])
})

test('mobile hub search and guide remain usable', async ({ page }) => {
  const errors = collectConsoleErrors(page)
  await page.setViewportSize({ width: 360, height: 740 })
  await page.goto('/modo-alerta/')
  await page.getByRole('button', { name: 'Abrir alerta y centro de crisis' }).click()
  await expect(page.getByRole('heading', { name: 'CENTRO DE CRISIS' })).toBeInViewport()
  await expect(
    page.getByRole('tab', { name: /Sección ALERTAS, seleccionada/ }),
  ).toHaveAttribute('aria-selected', 'true')
  await expect(page.getByText('AVISO DMH VIGENTE')).toBeVisible()
  await page.getByRole('tab', { name: /ALBERGUES/ }).click()
  await expect(page.getByRole('tab', { name: /ALBERGUES/ })).toBeInViewport()
  await page.getByLabel('Buscar refugio o zona').fill('norte')
  await expect(page.getByText('2 resultados')).toBeVisible()
  await expect(page.getByText('EX COPACO')).toBeVisible()
  await page.getByRole('tab', { name: /QUÉ HACER/ }).click()
  await expect(page.getByRole('tab', { name: /QUÉ HACER/ })).toBeInViewport()
  await expect(page.getByRole('tab', { name: /ALBERGUES/ })).toBeInViewport()
  expect(
    await page.evaluate(() => {
      const strip = document.querySelector('.emergency-strip')?.getBoundingClientRect()
      const tab = document
        .querySelector('[role="tab"][aria-selected="true"]')
        ?.getBoundingClientRect()
      return Boolean(strip && tab && tab.top >= strip.bottom - 1)
    }),
  ).toBe(true)
  await page.getByRole('button', { name: /Luz, agua y gas/ }).click()
  await expect(page.getByText(/no uses ascensores/)).toBeVisible()
  await expect(
    page.getByRole('link', { name: 'Llamar al 911, Policía Nacional' }),
  ).toBeVisible()
  expect(errors).toEqual([])
})

test('desktop uses two-column home layout', async ({ page }) => {
  const errors = collectConsoleErrors(page)
  await page.setViewportSize({ width: 1280, height: 900 })
  await page.goto('/modo-alerta/')
  const river = await page
    .locator('.home-grid > .hud-panel.accent-orange')
    .first()
    .boundingBox()
  const weather = await page
    .locator('.home-grid > .hud-panel.accent-cyan')
    .first()
    .boundingBox()
  expect(river).not.toBeNull()
  expect(weather).not.toBeNull()
  expect(weather!.x).toBeGreaterThan(river!.x + 100)
  expect(Math.abs(weather!.y - river!.y)).toBeLessThan(80)
  expect(errors).toEqual([])
})

test('browser back closes the crisis hub', async ({ page }) => {
  const errors = collectConsoleErrors(page)
  await page.goto('/modo-alerta/')
  await page.getByRole('button', { name: 'Abrir alerta y centro de crisis' }).click()
  await expect(page.getByRole('heading', { name: 'CENTRO DE CRISIS' })).toBeVisible()
  await page.goBack()
  await expect(page.getByRole('heading', { name: 'MODO ALERTA' })).toBeVisible()
  await expect(page.getByRole('heading', { name: 'CENTRO DE CRISIS' })).toHaveCount(0)
  expect(errors).toEqual([])
})

test('offline reload serves app shell and cached snapshot', async ({
  page,
  context,
  browserName,
}) => {
  test.skip(browserName !== 'chromium', 'offline SW check on Chromium')
  await page.goto('/modo-alerta/')
  await expect(page.getByText('LIVE')).toBeVisible()
  await page.evaluate(async () => {
    await navigator.serviceWorker.ready
  })
  const controlled = await page.evaluate(() => Boolean(navigator.serviceWorker.controller))
  if (!controlled) {
    await page.reload()
    await expect(page.getByText('LIVE')).toBeVisible()
  }
  await page.unroute('**/snapshot.json*')
  await context.setOffline(true)
  await page.reload()
  await expect(page.getByRole('heading', { name: 'MODO ALERTA' })).toBeVisible()
  await expect(page.getByText('CACHÉ')).toBeVisible()
  await expect(page.getByText('9,17 m').first()).toBeVisible()
  await context.setOffline(false)
})

test('200 percent text keeps strip, APK button and search usable', async ({ page }) => {
  const errors = collectConsoleErrors(page)
  await page.setViewportSize({ width: 360, height: 740 })
  await page.goto('/modo-alerta/')
  await page.evaluate(() => {
    document.documentElement.style.fontSize = '200%'
    window.dispatchEvent(new Event('resize'))
  })
  await expect(page.getByText('POL.')).toBeVisible()
  await expect(
    page.getByRole('link', { name: 'Llamar al 911, Policía Nacional' }),
  ).toBeInViewport()
  await expect(page.getByRole('link', { name: /DESCARGAR APK/ })).toBeInViewport()
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth + 1,
    ),
  ).toBe(true)

  await page.getByRole('button', { name: 'Abrir alerta y centro de crisis' }).click()
  await expect(page.getByRole('heading', { name: 'CENTRO DE CRISIS' })).toBeInViewport()
  await expect(
    page.getByRole('tab', { name: /Sección ALERTAS, seleccionada/ }),
  ).toHaveAttribute('aria-selected', 'true')
  await page.getByRole('tab', { name: /ALBERGUES/ }).click()
  const search = page.getByLabel('Buscar refugio o zona')
  await search.scrollIntoViewIfNeeded()
  await expect(search).toBeInViewport()
  await search.fill('norte')
  await expect(page.getByText('2 resultados')).toBeInViewport()
  await expect(page.getByText('EX COPACO')).toBeInViewport()
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth + 1,
    ),
  ).toBe(true)

  await page.getByRole('tab', { name: /QUÉ HACER/ }).click()
  await expect(page.getByRole('tab', { name: /QUÉ HACER/ })).toBeInViewport()
  await expect(page.getByRole('tab', { name: /ALBERGUES/ })).toBeInViewport()
  expect(
    await page.evaluate(() => {
      const strip = document.querySelector('.emergency-strip')?.getBoundingClientRect()
      const tab = document
        .querySelector('[role="tab"][aria-selected="true"]')
        ?.getBoundingClientRect()
      return Boolean(strip && tab && tab.top >= strip.bottom - 1)
    }),
  ).toBe(true)
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth + 1,
    ),
  ).toBe(true)

  await page.setViewportSize({ width: 320, height: 640 })
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth + 1,
    ),
  ).toBe(true)
  expect(errors).toEqual([])
})
