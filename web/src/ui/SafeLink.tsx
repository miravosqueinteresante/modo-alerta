import type { ComponentChildren } from 'preact'
import { isSafeHttpsUrl, isSafeNewsUrl } from '../data/urls'

export interface SafeLinkProps {
  url: string
  kind: 'news' | 'https'
  children: ComponentChildren
  className?: string
  ariaLabel?: string
}

export function SafeLink({ url, kind, children, className, ariaLabel }: SafeLinkProps) {
  const safe = kind === 'news' ? isSafeNewsUrl(url) : isSafeHttpsUrl(url)
  if (!safe) {
    return <span className={className}>{children}</span>
  }
  return (
    <a
      href={url}
      className={className}
      target="_blank"
      rel="noopener noreferrer"
      aria-label={ariaLabel}
    >
      {children}
    </a>
  )
}
