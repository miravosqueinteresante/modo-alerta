import { fireEvent, render, screen, within } from '@testing-library/preact'
import { describe, expect, it, vi } from 'vitest'
import { parseSnapshot } from '../data/parser'
import type { NewsItem, OfficialAlertsInfo, WeatherInfo } from '../data/types'
import { FIXTURE_NOW_MS, readSnapshotFixtureRaw } from '../test/fixtures'
import { BasinRainPanel } from './BasinRainPanel'
import { CrisisQuickRow } from './CrisisQuickRow'
import { NewsPanel } from './NewsPanel'
import { NewsScreen } from './NewsScreen'
import { WeatherPanel } from './WeatherPanel'

const snapshot = parseSnapshot(readSnapshotFixtureRaw())
const baseWeather = snapshot.locations[0].weather as WeatherInfo

function richWeather(): WeatherInfo {
  const hourly = Array.from({ length: 25 }, (_, index) => {
    const total = 20 + index
    const day = total >= 24 ? '2026-12-28' : '2026-12-27'
    const probability = index < 3 ? 60 + index * 10 : 30 + (index % 7) * 10
    return {
      time: `${day}T${String(total % 24).padStart(2, '0')}:00:00-03:00`,
      precipitationMm: index < 3 ? 0.5 : 0.2,
      temperatureC: 26 + (index % 5),
      precipitationProbabilityPct: probability,
    }
  })
  return {
    ...baseWeather,
    modeledAt: '2026-12-27T19:00:00-03:00',
    validFrom: '2026-12-27T20:00:00-03:00',
    validUntil: '2026-12-28T20:00:00-03:00',
    temperatureC: 26.5,
    apparentTemperatureC: 30.2,
    relativeHumidityPct: 78,
    cloudCoverPct: 92,
    precipitationMm: 0.4,
    weatherCode: 63,
    windSpeedKmh: 12.5,
    condition: 'rain',
    hourly,
  }
}

function makeNews(count: number): NewsItem[] {
  return Array.from({ length: count }, (_, index) => ({
    id: `item-${index + 1}`,
    title: `Titular ${index + 1}`,
    source: 'ABC Color',
    url: `https://www.abc.com.py/${index + 1}`,
    publishedAt: '2026-12-27T15:30:00-03:00',
    snippet: 'Extracto de prueba',
  }))
}

describe('CrisisQuickRow', () => {
  const alerts = snapshot.crisis?.officialAlerts as OfficialAlertsInfo

  it('shows alert summary and opens the crisis hub', () => {
    const onOpen = vi.fn()
    render(<CrisisQuickRow alerts={alerts} onOpen={onOpen} />)
    expect(screen.getByText('ALERTA Y CENTRO DE CRISIS')).toBeInTheDocument()
    expect(screen.getByText('Alertas · albergues · guía · rutas')).toBeInTheDocument()
    expect(screen.getByText('AVISO DMH VIGENTE · 27/12/2026')).toBeInTheDocument()
    expect(screen.getByText('Lluvias con tormentas')).toBeInTheDocument()
    const button = screen.getByRole('button', { name: 'Abrir alerta y centro de crisis' })
    expect(button).toHaveAttribute('aria-describedby', 'quick-alert-summary')
    fireEvent.click(button)
    expect(onOpen).toHaveBeenCalledTimes(1)
  })

  it('shows explicit no-aviso and no-data states', () => {
    const noAviso: OfficialAlertsInfo = { ...alerts, dmhAviso: null }
    const first = render(<CrisisQuickRow alerts={noAviso} onOpen={() => {}} />)
    expect(screen.getByText('Sin aviso DMH vigente · consultado 27/12 17:30')).toBeInTheDocument()
    first.unmount()

    render(<CrisisQuickRow alerts={null} onOpen={() => {}} />)
    expect(
      screen.getByText('Sin alertas oficiales cargadas · consultá DMH y SEN/SATSEN.'),
    ).toBeInTheDocument()
  })
})

describe('WeatherPanel', () => {
  it('weather shows rain-focused metrics and current rain', () => {
    render(<WeatherPanel weather={richWeather()} nowMs={FIXTURE_NOW_MS} />)
    expect(screen.getByText('CLIMA//OPEN-METEO')).toBeInTheDocument()
    expect(screen.getByText('LLUVIA')).toBeInTheDocument()
    expect(screen.getByText('Lloviendo ahora · 0,4 mm')).toBeInTheDocument()
    expect(screen.getByText('HUMEDAD')).toBeInTheDocument()
    expect(screen.getByText('78 %')).toBeInTheDocument()
    expect(screen.getByText('NUBOSIDAD')).toBeInTheDocument()
    expect(screen.getByText('92 %')).toBeInTheDocument()
    expect(screen.getByText('PROB. LLUVIA 3H')).toBeInTheDocument()
    expect(screen.getByText('80 %')).toBeInTheDocument()
    expect(screen.getByText('PROB. LLUVIA 24H')).toBeInTheDocument()
    expect(screen.getByText('90 %')).toBeInTheDocument()
    expect(screen.getByText('LLUVIA 3 H')).toBeInTheDocument()
    expect(screen.getByText('1,5 mm')).toBeInTheDocument()
    expect(screen.getByText('LLUVIA 24 H')).toBeInTheDocument()
    expect(screen.getByText('5,7 mm')).toBeInTheDocument()
    expect(screen.getByText('SENSACIÓN')).toBeInTheDocument()
    expect(screen.getByText('30,2 °C')).toBeInTheDocument()
    expect(screen.getByText('VIENTO')).toBeInTheDocument()
    expect(screen.getByText('12,5 km/h')).toBeInTheDocument()
    expect(screen.getByText('MÁX')).toBeInTheDocument()
    expect(screen.getByText('30,0 °C')).toBeInTheDocument()
    expect(screen.getByText('MÍN')).toBeInTheDocument()
    expect(screen.getByText('26,0 °C')).toBeInTheDocument()
    expect(screen.getByText('MODELADO 27/12 19:00 · OPEN-METEO')).toBeInTheDocument()
  })

  it('legacy weather without new fields shows Sin dato', () => {
    render(
      <WeatherPanel
        weather={snapshot.locations[1].weather as WeatherInfo}
        nowMs={FIXTURE_NOW_MS}
      />,
    )
    expect(screen.getByText('SENSACIÓN')).toBeInTheDocument()
    expect(screen.getByText('VIENTO')).toBeInTheDocument()
    expect(screen.getAllByText('Sin dato').length).toBeGreaterThan(0)
  })

  it('marks expired weather forecast and shows Sin dato for null weather', () => {
    const expired = render(
      <WeatherPanel
        weather={richWeather()}
        nowMs={Date.parse('2026-12-29T00:00:00-03:00')}
      />,
    )
    expect(screen.getByText('PRONÓSTICO VENCIDO')).toBeInTheDocument()
    expect(screen.getAllByText('Sin dato').length).toBeGreaterThan(0)
    expired.unmount()
    render(<WeatherPanel weather={null} nowMs={FIXTURE_NOW_MS} />)
    expect(screen.getByText('CLIMA//OPEN-METEO')).toBeInTheDocument()
    expect(screen.getByText('SIN DATO')).toBeInTheDocument()
  })
})

describe('BasinRainPanel', () => {
  it('basin rain shows modeled averages and disclaimer', () => {
    render(<BasinRainPanel info={snapshot.crisis?.basinRain ?? null} />)
    expect(screen.getByText('LLUVIA//CUENCAS')).toBeInTheDocument()
    expect(
      screen.getByText(
        'Modelado 27/12 17:00 · Open-Meteo · no es observación oficial ni alerta',
      ),
    ).toBeInTheDocument()
    expect(screen.getByText('Cuenca alta del Río Paraguay (Pantanal)')).toBeInTheDocument()
    expect(screen.getByText('Cuenca alta del Río Paraná (Brasil/Itaipú)')).toBeInTheDocument()
    expect(
      screen.getAllByText('7 días: 10,5 mm · 14 días: 21 mm · 30 días: 45 mm'),
    ).toHaveLength(2)
  })

  it('handles missing basin data', () => {
    render(<BasinRainPanel info={null} />)
    expect(
      screen.getByText('Sin dato de lluvia en cuencas. Consultá DMH e Itaipú.'),
    ).toBeInTheDocument()
  })
})

describe('NewsPanel y NewsScreen', () => {
  it('news panel shows empty state and three headlines limit', () => {
    const empty = render(<NewsPanel items={[]} nowMs={FIXTURE_NOW_MS} onOpenFeed={() => {}} />)
    expect(within(empty.container as HTMLElement).getByText('SIN TITULARES')).toBeInTheDocument()
    empty.unmount()

    const onOpen = vi.fn()
    render(<NewsPanel items={makeNews(5)} nowMs={FIXTURE_NOW_MS} onOpenFeed={onOpen} />)
    expect(screen.getByText('Titular 1')).toBeInTheDocument()
    expect(screen.getByText('Titular 3')).toBeInTheDocument()
    expect(screen.queryByText('Titular 4')).not.toBeInTheDocument()
    const button = screen.getByRole('button', { name: 'ABRIR FEED' })
    fireEvent.click(button)
    expect(onOpen).toHaveBeenCalledTimes(1)
  })

  it('no feed button with two news', () => {
    render(<NewsPanel items={makeNews(2)} nowMs={FIXTURE_NOW_MS} onOpenFeed={() => {}} />)
    expect(screen.getByText('Titular 2')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'ABRIR FEED' })).not.toBeInTheDocument()
  })

  it('news links are safe external anchors and NewsScreen shows all items with back', () => {
    const onBack = vi.fn()
    const unsafe: NewsItem = {
      ...makeNews(1)[0],
      id: 'bad',
      title: 'Titular inseguro',
      url: 'javascript:alert(1)',
    }
    const items = [...makeNews(5), unsafe]
    render(<NewsScreen items={items} nowMs={FIXTURE_NOW_MS} onBack={onBack} />)
    expect(screen.getByText('Titular 5')).toBeInTheDocument()
    const safeLink = screen.getByRole('link', { name: /Titular 1/ })
    expect(safeLink).toHaveAttribute('href', 'https://www.abc.com.py/1')
    expect(safeLink).toHaveAttribute('target', '_blank')
    expect(safeLink.getAttribute('rel')).toContain('noopener')
    expect(safeLink.getAttribute('rel')).toContain('noreferrer')
    expect(screen.queryByRole('link', { name: /Titular inseguro/ })).not.toBeInTheDocument()
    expect(screen.getByText('Titular inseguro')).toBeInTheDocument()
    expect(screen.getByText(/SIN RESUMEN GENERADO POR IA/)).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'VOLVER' }))
    expect(onBack).toHaveBeenCalledTimes(1)
  })
})
