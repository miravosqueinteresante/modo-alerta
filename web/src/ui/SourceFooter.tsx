import { WEB_VERSION } from './constants'

export function SourceFooter() {
  return (
    <footer className="source-footer">
      <p>FUENTES: SIAGUAPY · DMH · SEN · OPEN-METEO · MEDIOS</p>
      <p className="footer-warning">NO ES ALERTA OFICIAL · DMH/SEN</p>
      <p className="footer-meta">WEB v{WEB_VERSION}</p>
    </footer>
  )
}
