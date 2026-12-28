import { render, screen } from '@testing-library/preact'
import { App } from './app'

it('renders app shell heading and loading placeholder', () => {
  render(<App />)
  expect(screen.getByRole('heading', { name: 'MODO ALERTA' })).toBeInTheDocument()
  expect(screen.getByText('INICIALIZANDO SNAPSHOT…')).toBeInTheDocument()
})
