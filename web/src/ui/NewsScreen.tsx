import { formatRelativeTime } from '../data/formatters'
import type { NewsItem } from '../data/types'
import { SafeLink } from './SafeLink'

export interface NewsScreenProps {
  items: NewsItem[]
  nowMs: number
  onBack: () => void
}

export function NewsItemRow({ item, nowMs }: { item: NewsItem; nowMs: number }) {
  const sourceLabel = item.source?.toUpperCase() ?? 'SIN DATO'
  const meta = `${sourceLabel} · ${formatRelativeTime(item.publishedAt, nowMs).toUpperCase()}`
  return (
    <SafeLink url={item.url ?? ''} kind="news" className="news-item">
      <span className="news-title">{item.title}</span>
      <span className="news-meta">
        <span className="news-dot" aria-hidden="true" />
        {meta}
      </span>
    </SafeLink>
  )
}

export function NewsScreen({ items, nowMs, onBack }: NewsScreenProps) {
  return (
    <section className="news-screen" aria-labelledby="news-title">
      <div className="screen-head">
        <div>
          <p className="screen-kicker">CRISIS//FEED</p>
          <h2 id="news-title" className="screen-title">
            TITULARES DE LA CRISIS
          </h2>
        </div>
        <button type="button" className="btn btn-outline" onClick={onBack}>
          VOLVER
        </button>
      </div>
      {items.length === 0 ? (
        <p className="empty-note">SIN TITULARES</p>
      ) : (
        <div className="news-list">
          {items.slice(0, 8).map((item) => (
            <NewsItemRow key={item.id || item.title} item={item} nowMs={nowMs} />
          ))}
        </div>
      )}
      <p className="news-disclaimer">
        SIN RESUMEN GENERADO POR IA. TITULARES Y EXTRACTOS DE MEDIOS LOCALES CON LINK A LA NOTA
        ORIGINAL.
      </p>
    </section>
  )
}
