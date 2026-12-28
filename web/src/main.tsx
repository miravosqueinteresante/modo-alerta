import { render } from 'preact'
import { App } from './app'
import './styles/tokens.css'
import './styles/app.css'

const root = document.getElementById('app')
if (root) {
  render(<App />, root)
}

if ('serviceWorker' in navigator) {
  import('virtual:pwa-register')
    .then(({ registerSW }) => {
      registerSW({ immediate: true })
    })
    .catch(() => {
      // La app sigue funcionando online si el registro del service worker falla.
    })
}
