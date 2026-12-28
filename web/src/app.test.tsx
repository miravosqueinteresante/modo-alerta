import { fireEvent, render, screen, waitFor, within } from '@testing-library/preact'
import { describe, expect, it } from 'vitest'
import { App } from './app'
import { APK_URL, RELEASES_URL } from './ui/constants'
import { FIXTURE_NOW_MS, memoryStorage, testRepository } from './test/helpers'
import { readSnapshotFixtureRaw } from './test/fixtures'

function fixtureRawString(): string {
  return JSON.stringify(readSnapshotFixtureRaw())
}

describe('App shell', () => {
  it('shows fallback when remote fails and refreshes to LIVE on success', async () => {
    let calls = 0
    const repo = testRepository({
      fallbackRaw: readSnapshotFixtureRaw(),
      remote: {
        fetchSnapshot: async () => {
          calls += 1
          if (calls === 1) throw new Error('offline')
          return fixtureRawString()
        },
      },
    })
    render(<App repository={repo} now={() => FIXTURE_NOW_MS} />)
    const updateButton = await screen.findByRole('button', { name: 'ACTUALIZAR' })
    await waitFor(() => expect(updateButton).toBeEnabled())
    expect(screen.getByText('RESPALDO')).toBeInTheDocument()
    expect(screen.getByText(/Datos de respaldo/)).toBeInTheDocument()
    expect(screen.getByText(/No se pudo actualizar/)).toBeInTheDocument()

    fireEvent.click(updateButton)
    expect(await screen.findByText('LIVE')).toBeInTheDocument()
    expect(screen.getAllByText('9,17 m').length).toBeGreaterThan(0)
    expect(screen.queryByText(/No se pudo actualizar/)).not.toBeInTheDocument()
  })

  it('selects and persists location', async () => {
    const repo = testRepository({
      storage: memoryStorage({ 'modo-alerta.snapshot.v1': fixtureRawString() }),
      remote: { fetchSnapshot: async () => fixtureRawString() },
    })
    render(<App repository={repo} now={() => FIXTURE_NOW_MS} />)
    const concepcion = await screen.findByRole('button', { name: 'Ubicación Concepción' })
    fireEvent.click(concepcion)
    expect(localStorage.getItem('modo-alerta.location')).toBe('concepcion')
    expect(concepcion).toHaveAttribute('aria-pressed', 'true')
    expect(await screen.findByText('9,62 m')).toBeInTheDocument()
  })

  it('emergency strip is sticky and uses tel links', () => {
    render(
      <App
        repository={testRepository({ remote: { fetchSnapshot: async () => fixtureRawString() } })}
        now={() => FIXTURE_NOW_MS}
      />,
    )
    const strip = screen.getByRole('navigation', { name: 'Emergencias' })
    expect(strip).toHaveClass('emergency-strip')
    expect(screen.getByRole('link', { name: 'Llamar al 911, Policía Nacional' })).toHaveAttribute(
      'href',
      'tel:911',
    )
    expect(
      screen.getByRole('link', { name: 'Llamar al 132, Bomberos Voluntarios' }),
    ).toHaveAttribute('href', 'tel:132')
    expect(
      screen.getByRole('link', { name: 'Llamar al 141, SEME Ambulancias' }),
    ).toHaveAttribute('href', 'tel:141')
  })

  it('header exposes APK download latest release and sources dialog', async () => {
    render(
      <App
        repository={testRepository({ remote: { fetchSnapshot: async () => fixtureRawString() } })}
        now={() => FIXTURE_NOW_MS}
      />,
    )
    const apk = screen.getByRole('link', { name: /DESCARGAR APK/ })
    expect(apk).toHaveAttribute('href', APK_URL)
    expect(apk).toHaveAttribute('target', '_blank')
    expect(apk.getAttribute('rel')).toContain('noopener')
    expect(apk.getAttribute('rel')).toContain('noreferrer')

    fireEvent.click(screen.getByRole('button', { name: 'FUENTES' }))
    const dialog = await screen.findByRole('dialog', { name: 'FUENTES Y AVISOS' })
    expect(dialog).toBeInTheDocument()
    expect(within(dialog).getByText(/HOY/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Notas y SHA-256/ })).toHaveAttribute(
      'href',
      RELEASES_URL,
    )
    expect(screen.getByText('WEB v1.0.0')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'CERRAR' })).toHaveFocus()
    fireEvent.click(screen.getByRole('button', { name: 'CERRAR' }))
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())

    fireEvent.click(screen.getByRole('button', { name: 'FUENTES' }))
    await screen.findByRole('dialog')
    fireEvent.keyDown(document, { key: 'Escape' })
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  })

  it('abbreviates emergency roles when root font size is 200%', () => {
    document.documentElement.style.fontSize = '200%'
    render(
      <App
        repository={testRepository({ remote: { fetchSnapshot: async () => fixtureRawString() } })}
        now={() => FIXTURE_NOW_MS}
      />,
    )
    expect(screen.getByText('POL.')).toBeInTheDocument()
    expect(screen.getByText('BOMB.')).toBeInTheDocument()
    expect(screen.getByText('AMB.')).toBeInTheDocument()
  })

  it('opens news feed overlay and returns to main content', async () => {
    const raw = JSON.parse(fixtureRawString())
    raw.news.items = Array.from({ length: 5 }, (_, index) => ({
      id: `feed${index + 1}`,
      title: `Titular ${index + 1}`,
      source: 'ABC Color',
      url: `https://www.abc.com.py/${index + 1}`,
      published_at: '2026-12-27T15:30:00-03:00',
      snippet: 'Extracto',
    }))
    const rawString = JSON.stringify(raw)
    const repo = testRepository({
      storage: memoryStorage({ 'modo-alerta.snapshot.v1': rawString }),
      remote: { fetchSnapshot: async () => rawString },
    })
    render(<App repository={repo} now={() => FIXTURE_NOW_MS} />)
    const feedButton = await screen.findByRole('button', { name: 'ABRIR FEED' })
    fireEvent.click(feedButton)
    expect(await screen.findByText('Titular 5')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'VOLVER' })).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'VOLVER' }))
    expect(await screen.findByRole('button', { name: 'FUENTES' })).toBeInTheDocument()
  })

  it('shows SIN ENLACE with retry when fallback and cache are unavailable', () => {
    const repo = testRepository({
      fallbackRaw: { nope: true },
      storage: memoryStorage(),
    })
    render(<App repository={repo} now={() => FIXTURE_NOW_MS} />)
    expect(screen.getByText('SIN ENLACE')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'REINTENTAR' })).toBeEnabled()
  })
})
