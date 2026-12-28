import type { NewsItem } from '../data/types'
import { HudPanel } from './HudPanel'
import { NewsItemRow } from './NewsScreen'

export interface NewsPanelProps {
  items: NewsItem[]
  nowMs: number
  onOpenFeed: () => void
}

export function NewsPanel({ items, nowMs, onOpenFeed }: NewsPanelProps) {
  return (
    <HudPanel label="CRISIS//FEED" index="03" accent="yellow">
      <h3 className="panel-title">TITULARES DE LA CRISIS</h3>
      {items.length === 0 ? (
        <p className="empty-note">SIN TITULARES</p>
      ) : (
        <>
          <div className="news-list">
            {items.slice(0, 3).map((item) => (
              <NewsItemRow key={item.id || item.title} item={item} nowMs={nowMs} />
            ))}
          </div>
          {items.length > 3 && (
            <button type="button" className="btn btn-yellow" onClick={onOpenFeed}>
              ABRIR FEED
            </button>
          )}
        </>
      )}
    </HudPanel>
  )
}
