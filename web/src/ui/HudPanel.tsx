import type { ComponentChildren } from 'preact'

export interface HudPanelProps {
  label: string
  index?: string
  accent?: 'orange' | 'cyan' | 'yellow'
  warning?: boolean
  className?: string
  children: ComponentChildren
}

export function HudPanel({
  label,
  index,
  accent = 'orange',
  warning = false,
  className = '',
  children,
}: HudPanelProps) {
  return (
    <section className={`hud-panel accent-${accent}${warning ? ' is-warning' : ''} ${className}`.trim()}>
      <div className="hud-panel-head">
        <span className="hud-panel-dot" aria-hidden="true" />
        <h2 className="hud-panel-label">{label}</h2>
        {index && <span className="hud-panel-index">{index}</span>}
      </div>
      <div className="hud-panel-body">{children}</div>
    </section>
  )
}
