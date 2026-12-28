import { useState } from 'preact/hooks'
import { firstSentence } from '../data/formatters'
import type { GuidanceInfo } from '../data/types'

export interface GuideTabProps {
  guidance: GuidanceInfo | null
}

type Stage = 'antes' | 'durante' | 'despues'

const STAGES: Array<{ id: Stage; label: string }> = [
  { id: 'antes', label: 'ANTES' },
  { id: 'durante', label: 'DURANTE' },
  { id: 'despues', label: 'DESPUÉS' },
]

export function GuideTab({ guidance }: GuideTabProps) {
  const [stage, setStage] = useState<Stage>('durante')
  const [expanded, setExpanded] = useState<{ stage: Stage; title: string | null }>({
    stage: 'durante',
    title: null,
  })

  if (!guidance) {
    return (
      <p className="empty-note">
        Sin guía cargada. Seguí las instrucciones oficiales de SEN, DMH y MSPBS.
      </p>
    )
  }
  const sections = guidance.sections
  const items =
    stage === 'antes'
      ? (sections?.antes ?? [])
      : stage === 'despues'
        ? (sections?.despues ?? [])
        : (sections?.durante ?? [])
  const openTitle = expanded.stage === stage ? expanded.title : null
  const toggle = (title: string) => {
    setExpanded((previous) => ({
      stage,
      title: previous.stage === stage && previous.title === title ? null : title,
    }))
  }
  const chooseStage = (next: Stage) => {
    setStage(next)
    setExpanded({ stage: next, title: null })
  }

  return (
    <div className="guide-tab">
      <div className="guide-stages" role="group" aria-label="Etapas de la guía">
        {STAGES.map((item) => {
          const active = item.id === stage
          return (
            <button
              key={item.id}
              type="button"
              className={`guide-stage${active ? ' is-active' : ''}`}
              aria-pressed={active}
              aria-label={`Etapa ${item.label}${active ? ', seleccionada' : ''}`}
              onClick={() => chooseStage(item.id)}
            >
              {item.label}
            </button>
          )
        })}
      </div>
      <div className="guide-list">
        {items.map((item, index) => {
          const summary = firstSentence(item.text)
          const hasMore = summary !== item.text.trim()
          const isOpen = openTitle === item.title
          return (
            <button
              key={item.title}
              type="button"
              className={`guide-item${isOpen ? ' is-open' : ''}`}
              aria-expanded={hasMore ? isOpen : undefined}
              onClick={() => {
                if (hasMore) toggle(item.title)
              }}
            >
              <span className="guide-index">{String(index + 1).padStart(2, '0')}</span>
              <span className="guide-copy">
                <span className="guide-title">{item.title}</span>
                <span className={`guide-text${isOpen ? ' is-full' : ''}`}>
                  {isOpen ? item.text : summary}
                </span>
                {hasMore && (
                  <span className="guide-action">{isOpen ? 'OCULTAR' : 'VER MÁS'}</span>
                )}
              </span>
            </button>
          )
        })}
      </div>
      {guidance.attribution && (
        <p className="guide-attribution">{guidance.attribution}</p>
      )}
      {guidance.disclaimer && <p className="guide-disclaimer">{guidance.disclaimer}</p>}
    </div>
  )
}
