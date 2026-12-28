import type { Page } from '@playwright/test'

export const FIXED_TIME = new Date('2026-12-27T19:30:00-03:00')

export async function mockSnapshot(page: Page, raw: unknown): Promise<void> {
  await page.route('**/snapshot.json*', (route) =>
    route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(raw),
    }),
  )
}

export function collectConsoleErrors(page: Page): string[] {
  const errors: string[] = []
  page.on('console', (message) => {
    if (message.type() === 'error') errors.push(message.text())
  })
  page.on('pageerror', (error) => errors.push(error.message))
  return errors
}
