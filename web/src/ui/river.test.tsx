import { render, screen } from '@testing-library/preact'
import { describe, expect, it } from 'vitest'
import { parseSnapshot } from '../data/parser'
import { FIXTURE_NOW_MS, readSnapshotFixtureRaw } from '../test/fixtures'
import { ForecastPanel } from './ForecastPanel'
import { RiverHeroPanel } from './RiverHeroPanel'

const snapshot = parseSnapshot(readSnapshotFixtureRaw())

function renderRiver(locationId: string, nowMs: number = FIXTURE_NOW_MS) {
  const location = snapshot.locations.find((item) => item.id === locationId)!
  return render(
    <RiverHeroPanel
      location={location}
      generatedAt={snapshot.generatedAt}
      crisis={snapshot.crisis}
      nowMs={nowMs}
    />,
  )
}

describe('RiverHeroPanel', () => {
  it('asuncion shows forecast, thresholds and active band', () => {
    renderRiver('asuncion')
    expect(screen.getByText('RÍO PARAGUAY')).toBeInTheDocument()
    expect(screen.getByText('ASUNCIÓN')).toBeInTheDocument()
    expect(screen.getByLabelText('Indicador de estado Desastre')).toBeInTheDocument()
    // Nivel actual en el héroe y tarjeta HOY = MÁX HISTÓRICO.
    expect(screen.getAllByText('9,17 m')).toHaveLength(2)
    expect(screen.getByText('↑ +8 cm / 24 H')).toBeInTheDocument()
    expect(screen.getByText('PRONÓSTICO//DMH')).toBeInTheDocument()
    expect(screen.getByText('DMH proyecta 9,50–9,70 m')).toBeInTheDocument()
    expect(
      screen.getByText('Pico 26/12–05/01 · ±0,20 m · Emitido 23/12/2026'),
    ).toBeInTheDocument()
    expect(
      screen.getByText('Pronóstico oficial de DMH. No es una alerta ni pronóstico propio.'),
    ).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ver pronóstico oficial' })).toHaveAttribute(
      'href',
      'https://meteorologia.gov.py/2026/12/mesa-tecnica-hidrometeorologica',
    )
    expect(screen.getByText('UMBRALES OFICIALES (SIAGUAPY)')).toBeInTheDocument()
    expect(screen.getByText('BANDA ACTUAL: DESASTRE')).toBeInTheDocument()
    expect(screen.getByText('8,00 m')).toBeInTheDocument()
    expect(screen.getByText('1,17 m sobre')).toBeInTheDocument()
    expect(screen.getByText('4,67 m sobre')).toBeInTheDocument()
    expect(screen.getByText('NIVEL: SIAGUAPY · 27/12')).toBeInTheDocument()
    expect(screen.getByText('TENDENCIA: DMH · 27/12')).toBeInTheDocument()
  })

  it('pilar shows critical band, missing meters and single forecast value', () => {
    renderRiver('pilar')
    expect(screen.getByText('BANDA ACTUAL: CRÍTICO')).toBeInTheDocument()
    expect(screen.getByText('0,37 m sobre')).toBeInTheDocument()
    expect(screen.getByText('faltan 0,13 m')).toBeInTheDocument()
    expect(screen.getByText('DMH proyecta 9,70 m')).toBeInTheDocument()
  })

  it('encarnacion has no thresholds/forecast and shows parana caveat and lag', () => {
    renderRiver('encarnacion')
    expect(screen.getByText('RÍO PARANÁ')).toBeInTheDocument()
    expect(screen.getByText('SIN CLASIFICACIÓN DE ALERTA')).toBeInTheDocument()
    expect(
      screen.getByLabelText('Indicador de estado Sin clasificación de alerta'),
    ).toBeInTheDocument()
    expect(
      screen.getByText('Sin umbrales oficiales publicados para esta estación.'),
    ).toBeInTheDocument()
    expect(screen.getByText('Nivel y tendencia oficiales: DMH/SEN.')).toBeInTheDocument()
    expect(
      screen.getByText('SIAGUAPY no publica clasificación de alerta para el Río Paraná.'),
    ).toBeInTheDocument()
    expect(screen.getByText('NIVEL: DMH · 26/12 · 1 DÍA DE REZAGO')).toBeInTheDocument()
    expect(screen.getByText('TENDENCIA: DMH · 26/12 · 1 DÍA DE REZAGO')).toBeInTheDocument()
    expect(screen.queryByText('PRONÓSTICO//DMH')).not.toBeInTheDocument()
    expect(screen.queryByText('UMBRALES OFICIALES (SIAGUAPY)')).not.toBeInTheDocument()
  })

  it('concepcion chart exposes accessible chronological description and historical cards', () => {
    renderRiver('concepcion')
    expect(
      screen.getByRole('img', {
        name:
          'Evolución de Concepción: AYER* 9,69 m (26/12/26), derivado de variación 24 h; ' +
          'HOY 9,62 m (27/12/26). Referencias: MÁX histórico 9,70 m (25/12/26); ' +
          'MÍN histórico 0,34 m (07/01/68)',
      }),
    ).toBeInTheDocument()
    expect(screen.getByText('EVOLUCIÓN 24 H')).toBeInTheDocument()
    expect(screen.getByText('AYER* · 26/12/26')).toBeInTheDocument()
    expect(screen.getByText('HOY · 27/12/26')).toBeInTheDocument()
    expect(screen.getByText('MÁX HISTÓRICO')).toBeInTheDocument()
    expect(screen.getByText('MÍN HISTÓRICO')).toBeInTheDocument()
    expect(screen.getByText('9,70 m')).toBeInTheDocument()
    expect(screen.getByText('0,34 m')).toBeInTheDocument()
    expect(screen.getByText('25/12/2026')).toBeInTheDocument()
    expect(screen.getByText('07/01/1968')).toBeInTheDocument()
    expect(screen.queryByText('RANGO HISTÓRICO')).not.toBeInTheDocument()
  })

  it('shows historical max card or hoy max card for Asunción', () => {
    renderRiver('asuncion')
    expect(screen.getByText('HOY = MÁX HISTÓRICO · 27/12/26')).toBeInTheDocument()
    expect(screen.getByText('MÍN HISTÓRICO')).toBeInTheDocument()
    expect(screen.getByText('-1,61 m')).toBeInTheDocument()
  })

  it('falls back to Río Paraná by id when river_name is missing', () => {
    const location = { ...snapshot.locations[4], riverName: null }
    render(
      <RiverHeroPanel
        location={location}
        generatedAt={snapshot.generatedAt}
        crisis={snapshot.crisis}
        nowMs={FIXTURE_NOW_MS}
      />,
    )
    expect(screen.getByText('RÍO PARANÁ')).toBeInTheDocument()
  })
})

describe('ForecastPanel', () => {
  it('expires closed and still offers the official link', () => {
    render(
      <ForecastPanel
        forecast={snapshot.crisis?.forecast ?? null}
        locationId="asuncion"
        nowMs={Date.parse('2027-01-06T12:00:00-03:00')}
      />,
    )
    expect(screen.getByText('Sin pronóstico oficial vigente — consultá DMH.')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ver pronóstico oficial' })).toHaveAttribute(
      'href',
      'https://meteorologia.gov.py/2026/12/mesa-tecnica-hidrometeorologica',
    )
  })

  it('renders nothing for a location without official forecast', () => {
    const { container } = render(
      <ForecastPanel
        forecast={snapshot.crisis?.forecast ?? null}
        locationId="encarnacion"
        nowMs={FIXTURE_NOW_MS}
      />,
    )
    expect(container).toBeEmptyDOMElement()
  })
})
