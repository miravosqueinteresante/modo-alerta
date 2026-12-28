export interface CrisisQuickRowProps {
  onOpen: () => void
}

export function CrisisQuickRow({ onOpen }: CrisisQuickRowProps) {
  return (
    <button
      type="button"
      className="crisis-quick-row"
      aria-label="Abrir centro de crisis"
      onClick={onOpen}
    >
      <span className="quick-bar" aria-hidden="true" />
      <span className="quick-copy">
        <span className="quick-title">CENTRO DE CRISIS</span>
        <span className="quick-subtitle">Albergues · guía · rutas</span>
      </span>
      <span className="quick-action">ABRIR</span>
    </button>
  )
}
