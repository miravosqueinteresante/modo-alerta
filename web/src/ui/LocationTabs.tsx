import type { LocationSnapshot } from '../data/types'

export interface LocationTabsProps {
  locations: LocationSnapshot[]
  selectedId: string
  onSelect: (id: string) => void
}

export function LocationTabs({ locations, selectedId, onSelect }: LocationTabsProps) {
  return (
    <div className="location-tabs" role="group" aria-label="Ubicaciones">
      {locations.map((location) => {
        const selected = location.id === selectedId
        return (
          <button
            key={location.id}
            type="button"
            className={`location-tab${selected ? ' is-selected' : ''}`}
            aria-pressed={selected}
            aria-current={selected ? 'true' : undefined}
            aria-label={`Ubicación ${location.name}${selected ? ', seleccionada' : ''}`}
            onClick={() => onSelect(location.id)}
          >
            {selected && <span className="tab-dot" aria-hidden="true" />}
            <span>{location.name}</span>
          </button>
        )
      })}
    </div>
  )
}
