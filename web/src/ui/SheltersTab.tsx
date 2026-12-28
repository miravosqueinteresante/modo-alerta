import { useEffect, useRef, useState } from 'preact/hooks'
import {
  filterShelters,
  formatCount,
  formatDate,
  formatDateFull,
  isShelterDirectoryExpired,
} from '../data/formatters'
import type {
  ShelterItem,
  ShelterReference,
  SheltersInfo,
} from '../data/types'
import { SafeLink } from './SafeLink'
import { useLargeText } from './useLargeText'

export interface SheltersTabProps {
  shelters: SheltersInfo | null
  locationId: string | null
  locationName: string | null
  nowMs: number
}

function shelterDateLine(cutoff: string | null, verified: string | null): string {
  if (cutoff == null && verified == null) return 'Sin fecha de corte'
  if (cutoff === verified) return `Corte y verificación: ${formatDateFull(cutoff)}`
  return `Corte ${formatDateFull(cutoff)} · Verificado ${formatDateFull(verified)}`
}

function formatRefDate(raw: string): string {
  return /^\d{4}-\d{2}-\d{2}$/.test(raw) ? formatDateFull(raw) : raw
}

function ShelterRefCard({
  reference,
  prominent = false,
}: {
  reference: ShelterReference
  prominent?: boolean
}) {
  const title = `${reference.cityName?.toUpperCase() ?? ''} · ${reference.title ?? ''}`.trim()
  const meta = [
    reference.sourceName,
    reference.date ? formatRefDate(reference.date) : null,
    reference.nota,
  ]
    .filter(Boolean)
    .join(' · ')
  return (
    <SafeLink
      url={reference.sourceUrl ?? ''}
      kind="https"
      className={`shelter-ref-card${prominent ? ' is-prominent' : ''}`}
    >
      <span className="ref-head">
        <span className="ref-title-line">{title}</span>
        {reference.sourceUrl && <span className="ref-action">VER</span>}
      </span>
      {reference.description && <span className="ref-description">{reference.description}</span>}
      {meta && <span className="ref-meta">{meta}</span>}
    </SafeLink>
  )
}

function ShelterRow({ item }: { item: ShelterItem }) {
  const zone = item.zona || item.grupo || 'Zona sin dato'
  const metaParts: string[] = []
  if (item.capacidadFamilias != null) {
    metaParts.push(`Cap. ${formatCount(item.capacidadFamilias)}`)
  }
  if (item.familiasReportadas != null) {
    const date = item.familiasFecha ? ` (${formatDate(item.familiasFecha)})` : ''
    metaParts.push(`Fam. ${formatCount(item.familiasReportadas)}${date}`)
  }
  const meta = metaParts.join(' · ')
  return (
    <SafeLink
      url={item.mapsUrl ?? ''}
      kind="https"
      className="shelter-row"
      ariaLabel={item.mapsUrl ? `Abrir ubicación en Maps de ${item.nombre}` : undefined}
    >
      <span className="shelter-copy">
        <span className="shelter-name">{item.nombre}</span>
        <span className="shelter-zone">{zone}</span>
        {meta && <span className="shelter-meta">{meta}</span>}
      </span>
      {item.mapsUrl && <span className="shelter-action">MAPA</span>}
    </SafeLink>
  )
}

export function SheltersTab({
  shelters,
  locationId,
  locationName,
  nowMs,
}: SheltersTabProps) {
  const compact = useLargeText()
  const [query, setQuery] = useState('')
  const [searchFocused, setSearchFocused] = useState(false)
  const [showAll, setShowAll] = useState(false)
  const [showOtherRefs, setShowOtherRefs] = useState(false)
  const searchBlockRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (query.length > 0 || searchFocused) {
      searchBlockRef.current?.scrollIntoView?.({ block: 'nearest' })
    }
  }, [query, searchFocused])

  if (!shelters) {
    return (
      <p className="empty-note">
        Sin directorio de refugios cargado. Consultá al COE o a la municipalidad.
      </p>
    )
  }
  const expired = isShelterDirectoryExpired(shelters, nowMs)
  const selectedRef =
    locationId && locationId !== 'asuncion'
      ? shelters.references.find((reference) => reference.cityId === locationId) ?? null
      : null
  const otherRefs = shelters.references.filter((reference) => reference.cityId !== locationId)
  const asuncion = shelters.asuncion
  const filtered = asuncion ? filterShelters(asuncion.items, query) : []
  const limit = compact ? 5 : 6
  const visible = showAll ? filtered : filtered.slice(0, limit)

  return (
    <div className="shelters-tab">
      {locationId && locationId !== 'asuncion' && (
        <div className="shelter-city-block">
          <p className="section-kicker">TU CIUDAD · {(locationName ?? '').toUpperCase()}</p>
          {selectedRef ? (
            <ShelterRefCard reference={selectedRef} prominent />
          ) : (
            <p className="empty-note">
              Sin listado oficial verificado para esta ciudad. Consultá al COE o a la municipalidad.
            </p>
          )}
        </div>
      )}

      {asuncion && (
        <div className="shelter-asuncion">
          <p className="section-kicker">ASUNCIÓN</p>
          <div className="shelter-count-row">
            <span className="shelter-count">{formatCount(asuncion.items.length)}</span>
            <span className="shelter-count-copy">
              <span className="shelter-count-title">refugios en la matriz oficial</span>
              <span className="shelter-count-date">
                {shelterDateLine(asuncion.sourceCutoff ?? shelters.sourceCutoff, shelters.verifiedAt)}
              </span>
            </span>
          </div>
          {expired ? (
            <p className="shelter-expired">
              Listado vencido — no usar para decidir a dónde ir. Consultá la fuente oficial.
            </p>
          ) : (
            <>
              <p className="shelter-caveat">
                Sin dato oficial de ocupación. Confirmá con el COE antes de ir.
              </p>
              {asuncion.items.length > 0 && (
                <div
                  className="shelter-search-results"
                  ref={searchBlockRef}
                >
                  <div className="shelter-search">
                    <input
                      type="search"
                      className="shelter-input"
                      aria-label="Buscar refugio o zona"
                      placeholder="Buscar refugio o zona…"
                      value={query}
                      onInput={(event) => {
                        setQuery((event.currentTarget as HTMLInputElement).value)
                        setShowAll(false)
                      }}
                      onFocus={() => setSearchFocused(true)}
                      onBlur={() => setSearchFocused(false)}
                    />
                    {query.length > 0 && (
                      <button
                        type="button"
                        className="search-clear"
                        aria-label="Limpiar búsqueda"
                        onClick={() => {
                          setQuery('')
                          setShowAll(false)
                        }}
                      >
                        X
                      </button>
                    )}
                  </div>
                  {query.trim().length > 0 && (
                    <p className="search-count">
                      {filtered.length === 1 ? '1 resultado' : `${filtered.length} resultados`}
                    </p>
                  )}
                  {filtered.length === 0 ? (
                    <p className="empty-note">Sin resultados. Probá con otro nombre o zona.</p>
                  ) : (
                    <div className="shelter-list">
                      {visible.map((item) => (
                        <ShelterRow key={item.id} item={item} />
                      ))}
                    </div>
                  )}
                  {filtered.length > limit && (
                    <button
                      type="button"
                      className="btn btn-cyan"
                      onClick={() => setShowAll((value) => !value)}
                    >
                      {showAll ? 'Ver menos' : `Ver todos (${filtered.length})`}
                    </button>
                  )}
                </div>
              )}
            </>
          )}
          {asuncion.sourceUrl && (
            <SafeLink url={asuncion.sourceUrl} kind="https" className="compact-link-row">
              <span className="compact-link-copy">
                <span className="compact-link-label">Abrir matriz oficial</span>
              </span>
              <span className="compact-link-action">ABRIR</span>
            </SafeLink>
          )}
        </div>
      )}

      {otherRefs.length > 0 && (
        <div className="shelter-other-cities">
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => setShowOtherRefs((value) => !value)}
          >
            {showOtherRefs ? 'Ocultar otras ciudades' : `Otras ciudades (${otherRefs.length})`}
          </button>
          {showOtherRefs &&
            otherRefs.map((reference) => (
              <ShelterRefCard key={reference.cityId ?? reference.title ?? ''} reference={reference} />
            ))}
        </div>
      )}

      {shelters.nationalContext?.count != null && (
        <p className="shelter-national">
          {formatCount(shelters.nationalContext.count)} albergues en el país ·{' '}
          {shelters.nationalContext.source ?? 'Sin dato'} (
          {formatDate(shelters.nationalContext.date)}) · contexto, no directorio
        </p>
      )}
    </div>
  )
}
