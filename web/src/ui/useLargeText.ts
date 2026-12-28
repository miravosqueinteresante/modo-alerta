import { useEffect, useState } from 'preact/hooks'

function isLargeText(): boolean {
  if (typeof window === 'undefined' || typeof document === 'undefined') return false
  const raw = getComputedStyle(document.documentElement).fontSize
  const size = Number.parseFloat(raw || '16')
  return Number.isFinite(size) && size > 20
}

export function useLargeText(): boolean {
  const [large, setLarge] = useState(() => isLargeText())
  useEffect(() => {
    const update = () => setLarge(isLargeText())
    update()
    window.addEventListener('resize', update)
    return () => window.removeEventListener('resize', update)
  }, [])
  return large
}
