import { render, screen } from '@testing-library/preact'
import { describe, expect, it } from 'vitest'
import { SafeLink } from './SafeLink'

describe('SafeLink', () => {
  it('renders safe external links with target and rel', () => {
    render(
      <SafeLink url="https://www.abc.com.py/1" kind="news">
        Noticia
      </SafeLink>,
    )
    const link = screen.getByRole('link', { name: 'Noticia' })
    expect(link).toHaveAttribute('href', 'https://www.abc.com.py/1')
    expect(link).toHaveAttribute('target', '_blank')
    expect(link.getAttribute('rel')).toContain('noopener')
    expect(link.getAttribute('rel')).toContain('noreferrer')
  })

  it('renders plain span when URL is unsafe', () => {
    render(
      <SafeLink url="javascript:alert(1)" kind="news">
        Malicioso
      </SafeLink>,
    )
    expect(screen.queryByRole('link')).not.toBeInTheDocument()
    expect(screen.getByText('Malicioso')).toBeInTheDocument()
    render(
      <SafeLink url="http://www.abc.com.py/1" kind="https">
        HTTP
      </SafeLink>,
    )
    expect(screen.queryByRole('link', { name: 'HTTP' })).not.toBeInTheDocument()
  })
})
