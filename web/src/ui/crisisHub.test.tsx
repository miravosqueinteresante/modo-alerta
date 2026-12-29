import { fireEvent, render, screen } from '@testing-library/preact'
import { describe, expect, it } from 'vitest'
import { parseSnapshot } from '../data/parser'
import type { CrisisInfo } from '../data/types'
import { App } from '../app'
import { FIXTURE_NOW_MS, memoryStorage, testRepository } from '../test/helpers'
import { readSnapshotFixtureRaw } from '../test/fixtures'
import { CrisisHub } from './CrisisHub'

const snapshot = parseSnapshot(readSnapshotFixtureRaw())
const crisis = snapshot.crisis as CrisisInfo
const asuncion = snapshot.locations[0]
const pilar = snapshot.locations[3]

function renderHub(overrides: { crisis?: CrisisInfo | null; locationId?: string } = {}) {
  const location = snapshot.locations.find((l) => l.id === (overrides.locationId ?? 'asuncion'))!
  return render(
    <CrisisHub
      crisis={overrides.crisis === undefined ? crisis : overrides.crisis}
      location={location}
      nowMs={FIXTURE_NOW_MS}
      onBack={() => {}}
    />,
  )
}

describe('CrisisHub — Tarea 8', () => {
  it('quick row opens hub directly on alerts with tabs and forecast', async () => {
    const raw = JSON.stringify(readSnapshotFixtureRaw())
    const repo = testRepository({
      storage: memoryStorage({ 'modo-alerta.snapshot.v1': raw }),
      remote: { fetchSnapshot: async () => raw },
    })
    render(<App repository={repo} now={() => FIXTURE_NOW_MS} />)
    expect(await screen.findByText('ALERTA Y CENTRO DE CRISIS')).toBeInTheDocument()
    expect(screen.getByText('AVISO DMH VIGENTE · 27/12/2026')).toBeInTheDocument()
    expect(screen.getByText('Lluvias con tormentas')).toBeInTheDocument()
    const quickRow = await screen.findByRole('button', { name: 'Abrir alerta y centro de crisis' })
    fireEvent.click(quickRow)
    expect(
      await screen.findByRole('heading', { name: 'CENTRO DE CRISIS' }),
    ).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Llamar al 911, Policía Nacional' })).toBeVisible()
    expect(
      screen.getByRole('tab', { name: 'Sección ALERTAS, seleccionada, aviso vigente' }),
    ).toHaveAttribute('aria-selected', 'true')
    expect(screen.getByRole('tab', { name: 'Sección ALBERGUES' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Sección QUÉ HACER' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Sección RUTAS' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Sección LLUVIA' })).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: 'Sección TELÉFONOS' })).toBeInTheDocument()
    expect(screen.getByText('AVISO DMH VIGENTE')).toBeInTheDocument()
    expect(screen.getByText('Lluvias con tormentas')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Ver aviso oficial de DMH/ })).toBeInTheDocument()
    expect(screen.getByText('DMH · 9,50–9,70 m')).toBeInTheDocument()
    expect(
      screen.getByText('Pico 26/12–05/01 · ±0,20 m · emitido 23/12'),
    ).toBeInTheDocument()

    fireEvent.click(screen.getByRole('tab', { name: 'Sección ALBERGUES' }))
    expect(screen.getByRole('tab', { name: 'Sección ALBERGUES, seleccionada' })).toHaveAttribute(
      'aria-selected',
      'true',
    )
    expect(screen.getByText('refugios en la matriz oficial')).toBeInTheDocument()
    expect(screen.getByText('3')).toBeInTheDocument()
    expect(screen.getByText('Corte y verificación: 28/12/2026')).toBeInTheDocument()
    expect(
      screen.getByText('Sin dato oficial de ocupación. Confirmá con el COE antes de ir.'),
    ).toBeInTheDocument()
    expect(screen.getByText('Cañadon Chaqueño')).toBeInTheDocument()
    expect(screen.getByText('EX COPACO')).toBeInTheDocument()
    expect(screen.getByText(/230 albergues en el país/)).toBeInTheDocument()
  })

  it('shelter search ignores accents, shows count and clears', () => {
    renderHub()
    const input = screen.getByLabelText('Buscar refugio o zona')
    fireEvent.input(input, { target: { value: 'canadon' } })
    expect(screen.getByText('1 resultado')).toBeInTheDocument()
    expect(screen.getByText('Cañadon Chaqueño')).toBeInTheDocument()
    expect(screen.queryByText('EX COPACO')).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Limpiar búsqueda' }))
    expect(screen.getByText('EX COPACO')).toBeInTheDocument()
    expect(screen.getByText('Autocine')).toBeInTheDocument()
  })

  it('expired shelter directory is fail-closed', () => {
    const expired: CrisisInfo = {
      ...crisis,
      shelters: crisis.shelters
        ? { ...crisis.shelters, validUntil: '2026-12-27T00:00:00-03:00' }
        : null,
    }
    renderHub({ crisis: expired })
    expect(
      screen.getByText(
        'Listado vencido — no usar para decidir a dónde ir. Consultá la fuente oficial.',
      ),
    ).toBeInTheDocument()
    expect(screen.queryByText('Cañadon Chaqueño')).not.toBeInTheDocument()
  })

  it('selected city reference appears first and others expand', () => {
    renderHub({ locationId: 'pilar' })
    expect(screen.getByText('TU CIUDAD · PILAR')).toBeInTheDocument()
    expect(
      screen.getByText('PILAR · Plan de Contingencia Municipal 2026 · albergues previstos'),
    ).toBeInTheDocument()
    expect(
      screen.queryByText('ENCARNACIÓN · Albergue Ex DIBEN habilitado'),
    ).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Otras ciudades (4)' }))
    expect(
      screen.getByText('ENCARNACIÓN · Albergue Ex DIBEN habilitado'),
    ).toBeInTheDocument()
    expect(
      screen.getByText(/Villeta · Sin listado oficial nominal verificado/i),
    ).toBeInTheDocument()
  })

  it('hub tolerates snapshot without crisis section', () => {
    renderHub({ crisis: null })
    expect(screen.getByRole('tab', { name: 'Sección ALBERGUES, seleccionada' })).toBeInTheDocument()
    expect(
      screen.getByText(
        'Sin directorio de refugios cargado. Consultá al COE o a la municipalidad.',
      ),
    ).toBeInTheDocument()
  })
})
