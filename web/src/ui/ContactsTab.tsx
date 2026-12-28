import { useState } from 'preact/hooks'
import { formatDateFull } from '../data/formatters'
import type { EmergencyContact, EmergencyContactsInfo } from '../data/types'
import { isSafeHttpsUrl, telHref, whatsAppUrl } from '../data/urls'
import { SafeLink } from './SafeLink'

export interface ContactsTabProps {
  contacts: EmergencyContactsInfo | null
  locationId: string | null
  locationName: string | null
}

const PRIMARY_IDS = new Set(['911', '132', '141'])

function ContactCard({ contact }: { contact: EmergencyContact }) {
  const tel = telHref(contact.dial)
  const wa = contact.kind === 'whatsapp' ? whatsAppUrl(contact.dial) : null
  const confidence =
    contact.confidence === 'verified'
      ? 'Verificado'
      : contact.confidence === 'partial'
        ? 'Parcial'
        : 'Verificación sin dato'
  const cost = contact.cost === 'free' ? 'Gratuito' : 'Costo no verificado'
  return (
    <article className="contact-card">
      <p className="contact-label">{contact.label}</p>
      <div className="contact-main">
        <p className="contact-number">{contact.number}</p>
        <div className="contact-actions">
          {wa && (
            <a
              className="btn btn-orange"
              href={wa}
              target="_blank"
              rel="noopener noreferrer"
            >
              WhatsApp
            </a>
          )}
          {!wa && tel && (
            <a className="btn btn-orange" href={tel}>
              Llamar
            </a>
          )}
          {contact.sourceUrl && isSafeHttpsUrl(contact.sourceUrl) && (
            <SafeLink url={contact.sourceUrl} kind="https" className="contact-source">
              Fuente
            </SafeLink>
          )}
        </div>
      </div>
      {contact.note && <p className="contact-note">{contact.note}</p>}
      <p className="contact-meta">
        {confidence} {formatDateFull(contact.verifiedAt)} · {cost}
      </p>
    </article>
  )
}

export function ContactsTab({ contacts, locationId, locationName }: ContactsTabProps) {
  const [showOthers, setShowOthers] = useState(false)
  if (!contacts || contacts.items.length === 0) {
    return (
      <p className="empty-note">
        Sin teléfonos cargados. Usá los botones fijos 911 / 132 / 141.
      </p>
    )
  }
  const city = contacts.items.filter(
    (contact) => contact.scope === 'city' && contact.cityId === locationId,
  )
  const nationalOther = contacts.items.filter(
    (contact) => contact.scope === 'national' && !PRIMARY_IDS.has(contact.id),
  )
  const others = contacts.items.filter(
    (contact) => contact.scope === 'city' && contact.cityId !== locationId,
  )
  return (
    <div className="contacts-tab">
      <p className="section-kicker">
        TU CIUDAD{locationName ? ` · ${locationName.toUpperCase()}` : ''}
      </p>
      {city.length === 0 ? (
        <p className="empty-note">
          Sin teléfono municipal de emergencia verificado. Riesgo de vida: 911.
        </p>
      ) : (
        <div className="contact-list">
          {city.map((contact) => (
            <ContactCard key={contact.id} contact={contact} />
          ))}
        </div>
      )}
      {nationalOther.length > 0 && (
        <>
          <p className="section-kicker">INSTITUCIONALES</p>
          <div className="contact-list">
            {nationalOther.map((contact) => (
              <ContactCard key={contact.id} contact={contact} />
            ))}
          </div>
        </>
      )}
      {others.length > 0 && (
        <>
          <button
            type="button"
            className="btn btn-outline"
            onClick={() => setShowOthers((value) => !value)}
          >
            {showOthers ? 'Ocultar otros municipios' : `Ver otros municipios (${others.length})`}
          </button>
          {showOthers && (
            <div className="contact-list">
              {others.map((contact) => (
                <ContactCard key={contact.id} contact={contact} />
              ))}
            </div>
          )}
        </>
      )}
      {contacts.sourceNote && <p className="contacts-note">{contacts.sourceNote}</p>}
    </div>
  )
}
