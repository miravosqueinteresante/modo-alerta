import { useLargeText } from './useLargeText'

interface EmergencyItem {
  code: string
  fullRole: string
  shortRole: string
  description: string
  dial: string
}

const ITEMS: EmergencyItem[] = [
  {
    code: '911',
    fullRole: 'Policía',
    shortRole: 'Pol.',
    description: 'Llamar al 911, Policía Nacional',
    dial: 'tel:911',
  },
  {
    code: '132',
    fullRole: 'Bomberos',
    shortRole: 'Bomb.',
    description: 'Llamar al 132, Bomberos Voluntarios',
    dial: 'tel:132',
  },
  {
    code: '141',
    fullRole: 'Ambulancia',
    shortRole: 'Amb.',
    description: 'Llamar al 141, SEME Ambulancias',
    dial: 'tel:141',
  },
]

export function EmergencyStrip() {
  const largeText = useLargeText()
  return (
    <nav className="emergency-strip" aria-label="Emergencias">
      {ITEMS.map((item) => (
        <a
          key={item.code}
          className="emergency-btn"
          href={item.dial}
          aria-label={item.description}
        >
          <span className="emergency-code">{item.code}</span>
          <span className="emergency-role">
            {(largeText ? item.shortRole : item.fullRole).toUpperCase()}
          </span>
        </a>
      ))}
    </nav>
  )
}
