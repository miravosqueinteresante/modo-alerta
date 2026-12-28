import { useEffect, useRef } from 'preact/hooks'
import { DMH_URL, RELEASES_URL, SEN_URL, WEB_VERSION } from './constants'
import { SafeLink } from './SafeLink'

export interface SourcesDialogProps {
  onClose: () => void
}

export function SourcesDialog({ onClose }: SourcesDialogProps) {
  const closeRef = useRef<HTMLButtonElement>(null)
  const dialogRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    const previous = document.activeElement as HTMLElement | null
    closeRef.current?.focus()
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key !== 'Tab') return
      const root = dialogRef.current
      if (!root) return
      const focusables = Array.from(
        root.querySelectorAll<HTMLElement>('a[href], button:not([disabled])'),
      )
      if (focusables.length === 0) return
      const first = focusables[0]
      const last = focusables[focusables.length - 1]
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault()
        last.focus()
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault()
        first.focus()
      }
    }
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('keydown', onKeyDown)
      previous?.focus?.()
    }
  }, [])

  return (
    <div
      className="modal-backdrop"
      onClick={(event) => {
        if (event.target === event.currentTarget) onClose()
      }}
    >
      <div
        className="modal-panel"
        role="dialog"
        aria-modal="true"
        aria-labelledby="sources-title"
        ref={dialogRef}
      >
        <h2 id="sources-title">FUENTES Y AVISOS</h2>
        <p>
          Río: SIAGUAPY (MADES), DMH/DINAC y SEN. Clima: Open-Meteo (CC BY 4.0, uso no
          comercial). Medios: ABC Color, La Nación, NPY, La Tribuna y HOY.
        </p>
        <p>Titulares: solo título, extracto corto y link; sin resumen generado por IA.</p>
        <p className="modal-strong">
          No es una alerta oficial. Para avisos oficiales consultá DMH y SEN.
        </p>
        <p className="modal-links">
          <SafeLink url={DMH_URL} kind="https">
            DMH
          </SafeLink>
          {' · '}
          <SafeLink url={SEN_URL} kind="https">
            SEN
          </SafeLink>
          {' · '}
          <SafeLink url={RELEASES_URL} kind="https">
            Notas y SHA-256 del release
          </SafeLink>
        </p>
        <p className="modal-meta">WEB v{WEB_VERSION} · Modo Alerta</p>
        <div className="modal-actions">
          <button ref={closeRef} type="button" className="btn btn-outline" onClick={onClose}>
            CERRAR
          </button>
        </div>
      </div>
    </div>
  )
}
