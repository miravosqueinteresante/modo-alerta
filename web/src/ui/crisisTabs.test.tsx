import { fireEvent, render, screen } from '@testing-library/preact'
import { describe, expect, it } from 'vitest'
import { parseSnapshot } from '../data/parser'
import type {
  CrisisInfo,
  EmergencyContactsInfo,
  OfficialAlertsInfo,
  RoadEvent,
  RoadsServicesInfo,
} from '../data/types'
import { FIXTURE_NOW_MS, readSnapshotFixtureRaw } from '../test/fixtures'
import { AlertsTab } from './AlertsTab'
import { ContactsTab } from './ContactsTab'
import { CrisisHub } from './CrisisHub'
import { GuideTab } from './GuideTab'
import { RainTab } from './RainTab'
import { RoutesTab } from './RoutesTab'

const snapshot = parseSnapshot(readSnapshotFixtureRaw())
const crisis = snapshot.crisis as CrisisInfo
const alerts = crisis.officialAlerts as OfficialAlertsInfo
const routes = crisis.roadsServices as RoadsServicesInfo
const contacts = crisis.emergencyContacts as EmergencyContactsInfo

describe('ContactsTab', () => {
  it('contacts show city number, institutional lines and other municipalities', () => {
    render(<ContactsTab contacts={contacts} locationId="asuncion" locationName="Asunción" />)
    expect(screen.getByText('TU CIUDAD · ASUNCIÓN')).toBeInTheDocument()
    expect(screen.getByText('Asunción · DGGRRD (gestión de riesgo)')).toBeInTheDocument()
    const call = screen.getAllByRole('link', { name: 'Llamar' })[0]
    expect(call).toHaveAttribute('href', 'tel:0213269566')
    expect(screen.getAllByText('SEN · Contacto institucional (no despacho 24 h)')).toHaveLength(2)
    expect(screen.getByRole('button', { name: 'Ver otros municipios (5)' })).toBeInTheDocument()
  })

  it('contacts select city WhatsApp for Pilar and expand other municipalities', () => {
    render(<ContactsTab contacts={contacts} locationId="pilar" locationName="Pilar" />)
    expect(screen.getByText('TU CIUDAD · PILAR')).toBeInTheDocument()
    expect(screen.getByText('WhatsApp Ciudadano · COE Municipal')).toBeInTheDocument()
    const whatsapp = screen.getByRole('link', { name: 'WhatsApp' })
    expect(whatsapp).toHaveAttribute('href', 'https://wa.me/595975635041')
    expect(whatsapp).toHaveAttribute('target', '_blank')
    expect(whatsapp.getAttribute('rel')).toContain('noopener')
    fireEvent.click(screen.getByRole('button', { name: 'Ver otros municipios (5)' }))
    expect(screen.getByText('Asunción · DGGRRD (gestión de riesgo)')).toBeInTheDocument()
  })

  it('contacts handle missing data', () => {
    render(<ContactsTab contacts={null} locationId="asuncion" locationName="Asunción" />)
    expect(
      screen.getByText('Sin teléfonos cargados. Usá los botones fijos 911 / 132 / 141.'),
    ).toBeInTheDocument()
  })

  it('contacts never claim Verificado when confidence is missing', () => {
    const withoutConfidence: EmergencyContactsInfo = {
      ...contacts,
      items: contacts.items.map((contact) =>
        contact.id === 'asuncion_dggrrd' ? { ...contact, confidence: null } : contact,
      ),
    }
    render(
      <ContactsTab
        contacts={withoutConfidence}
        locationId="asuncion"
        locationName="Asunción"
      />,
    )
    expect(screen.getByText(/Verificación sin dato/)).toBeInTheDocument()
    expect(screen.getAllByText(/^Verificado 27\/12\/2026/)).toHaveLength(2)
  })
})

describe('AlertsTab', () => {
  it('alerts show active DMH aviso and official links', () => {
    render(<AlertsTab alerts={alerts} />)
    expect(screen.getByText('AVISO DMH VIGENTE')).toBeInTheDocument()
    expect(screen.getByText('Lluvias con tormentas')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Ver aviso oficial de DMH/ })).toHaveAttribute(
      'href',
      'https://www.meteorologia.gov.py/avisos',
    )
    expect(screen.getByRole('link', { name: /DMH · Boletín meteorológico especial/ })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /SEN · Lluvias y ríos/ })).toBeInTheDocument()
    expect(
      screen.getByRole('link', { name: /SEN · SATSEN \(app oficial de alertas tempranas\)/ }),
    ).toBeInTheDocument()
  })

  it('alerts fail open to links when no dmh aviso is present', () => {
    render(<AlertsTab alerts={{ ...alerts, dmhAviso: null }} />)
    expect(screen.getByText('Sin aviso DMH vigente')).toBeInTheDocument()
    expect(
      screen.getByRole('link', { name: /DMH · Avisos meteorológicos vigentes/ }),
    ).toHaveAttribute('href', 'https://www.meteorologia.gov.py/avisos')
  })

  it('alerts handle missing data', () => {
    render(<AlertsTab alerts={null} />)
    expect(
      screen.getByText('Sin alertas oficiales cargadas. Consultá DMH y SEN/SATSEN.'),
    ).toBeInTheDocument()
  })
})

describe('RoutesTab', () => {
  it('routes list official links and never invent events', () => {
    render(<RoutesTab section={routes} nowMs={FIXTURE_NOW_MS} />)
    const link = screen.getByRole('link', { name: /MOPC · Estado de las Rutas/ })
    expect(link).toHaveAttribute('href', 'https://mopc.gov.py/servicios/estado-de-las-rutas/')
    expect(link).toHaveAttribute('target', '_blank')
    expect(screen.getByText('Sin eventos oficiales recientes cargados.')).toBeInTheDocument()
  })

  it('routes show active events and hide expired ones with a count', () => {
    const base: RoadEvent = {
      id: 'evt',
      tipo: 'ruta',
      jurisdiccion: 'MOPC',
      ubicacion: 'Ruta PY02',
      estado: 'Circulación',
      descripcion: 'Tránsito habilitado con precaución.',
      fuenteNombre: 'MOPC',
      fuenteUrl: 'https://mopc.gov.py/servicios/estado-de-las-rutas/',
      fechaReporteFuente: '2026-12-27',
      verificadoEn: '2026-12-27',
      vigenciaHasta: '2026-12-28T10:00:00-03:00',
    }
    const section: RoadsServicesInfo = {
      ...routes,
      events: [
        base,
        {
          ...base,
          id: 'old',
          estado: 'Corte',
          ubicacion: 'Ruta vieja',
          descripcion: 'Evento viejo',
          vigenciaHasta: '2026-12-26T10:00:00-03:00',
        },
      ],
    }
    render(<RoutesTab section={section} nowMs={FIXTURE_NOW_MS} />)
    expect(screen.getByText('CIRCULACIÓN · Ruta PY02')).toBeInTheDocument()
    expect(screen.getByText('Tránsito habilitado con precaución.')).toBeInTheDocument()
    expect(screen.queryByText('Evento viejo')).not.toBeInTheDocument()
    expect(
      screen.getByText('1 evento(s) vencido(s) oculto(s). Consultá la fuente oficial.'),
    ).toBeInTheDocument()
  })
})

describe('RainTab', () => {
  it('rain tab shows modeled averages and official links', () => {
    render(<RainTab info={crisis.basinRain} />)
    expect(screen.getByText('Open-Meteo · modelado 27/12 17:00')).toBeInTheDocument()
    expect(
      screen.getByText('Promedio de 2 puntos proxy · no es observación oficial ni alerta'),
    ).toBeInTheDocument()
    expect(screen.getByText('Cuenca alta del Río Paraguay (Pantanal)')).toBeInTheDocument()
    expect(screen.getByText('Cuenca alta del Río Paraná (Brasil/Itaipú)')).toBeInTheDocument()
    expect(screen.getAllByText('7 DÍAS')).toHaveLength(2)
    expect(screen.getAllByText('14 DÍAS')).toHaveLength(2)
    expect(screen.getAllByText('30 DÍAS')).toHaveLength(2)
    expect(screen.getAllByText('10,5 mm')).toHaveLength(2)
    expect(screen.getAllByText('21 mm')).toHaveLength(2)
    expect(screen.getAllByText('45 mm')).toHaveLength(2)
    expect(
      screen.getByRole('link', { name: /DMH · Publicaciones/ }),
    ).toHaveAttribute('href', 'https://www.meteorologia.gov.py/publicaciones/')
    expect(screen.getByRole('link', { name: /Itaipú · Hidrología/ })).toHaveAttribute(
      'href',
      'https://www.itaipu.gov.py/energia/embalse/hidrologia',
    )
  })

  it('rain tab handles missing data', () => {
    render(<RainTab info={null} />)
    expect(
      screen.getByText('Sin dato de lluvia en cuencas. Consultá DMH e Itaipú.'),
    ).toBeInTheDocument()
  })
})

describe('GuideTab', () => {
  it('defaults to durante and expands one topic at a time', () => {
    render(<GuideTab guidance={crisis.guidance} />)
    expect(
      screen.getByRole('button', { name: 'Etapa DURANTE, seleccionada' }),
    ).toHaveAttribute('aria-pressed', 'true')
    expect(screen.getByText('Cables caídos')).toBeInTheDocument()
    expect(
      screen.getByText('No toques cables, postes ni estructuras metálicas caídas.'),
    ).toBeInTheDocument()
    expect(screen.queryByText(/no uses ascensores/)).not.toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: /Luz, agua y gas/ }))
    expect(screen.getByText(/no uses ascensores/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Luz, agua y gas/ })).toHaveAttribute(
      'aria-expanded',
      'true',
    )
    expect(screen.getByText('OCULTAR')).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: 'Etapa DESPUÉS' }))
    fireEvent.click(screen.getByRole('button', { name: /Agua segura/ }))
    expect(screen.getByText(/Herví el agua 5 minutos/)).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: /Botas y guantes \(leptospirosis\)/ }))
    expect(screen.getByText(/No camines descalzo/)).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: /Dengue/ }))
    expect(screen.getByText(/aspirina/)).toBeInTheDocument()
    expect(screen.getByText(/MSPBS\/DGVS/)).toBeInTheDocument()
    expect(screen.getByText(/No reemplaza instrucciones/)).toBeInTheDocument()
  })

  it('guide handles missing data', () => {
    render(<GuideTab guidance={null} />)
    expect(
      screen.getByText('Sin guía cargada. Seguí las instrucciones oficiales de SEN, DMH y MSPBS.'),
    ).toBeInTheDocument()
  })
})

describe('CrisisHub tabs integration', () => {
  it('switches between guide and contacts tabs', async () => {
    render(
      <CrisisHub
        crisis={crisis}
        location={snapshot.locations[0]}
        nowMs={FIXTURE_NOW_MS}
        onBack={() => {}}
      />,
    )
    fireEvent.click(screen.getByRole('tab', { name: /QUÉ HACER/ }))
    expect(
      await screen.findByRole('button', { name: 'Etapa DURANTE, seleccionada' }),
    ).toBeInTheDocument()
    fireEvent.click(screen.getByRole('tab', { name: /TELÉFONOS/ }))
    expect(await screen.findByText('TU CIUDAD · ASUNCIÓN')).toBeInTheDocument()
  })
})
