import type { DataChipState } from '../data/status'
import { dataChipLabel } from '../data/status'
import { APK_URL } from './constants'

export interface HeaderProps {
  chipState: DataChipState
  onShowSources: () => void
}

export function Header({ chipState, onShowSources }: HeaderProps) {
  const label = dataChipLabel(chipState)
  return (
    <header className="hud-header">
      <div className="hud-title-row">
        <div className="hud-title">
          <h1>MODO ALERTA</h1>
          <p className="hud-subtitle">MONITOR FLUVIAL // PY</p>
        </div>
        <div className="hud-actions">
          <button type="button" className="btn btn-outline" onClick={onShowSources}>
            FUENTES
          </button>
          <a
            className="btn btn-apk"
            href={APK_URL}
            target="_blank"
            rel="noopener noreferrer"
          >
            DESCARGAR APK
          </a>
        </div>
      </div>
      <div
        className={`data-chip data-chip-${chipState}`}
        role="status"
        aria-live="polite"
        aria-label={`Estado de datos ${label}`}
      >
        <span className="data-chip-dot" aria-hidden="true" />
        <span>{label}</span>
      </div>
    </header>
  )
}
