import { useEffect, useState } from 'react'

// A single timer refreshes relative labels even when the underlying records do not change.
const subscribers = new Set()
let timer

function refresh() {
  const now = new Date()
  for (const update of subscribers) update(now)
}

export default function useCurrentTime() {
  const [now, setNow] = useState(() => new Date())
  useEffect(() => {
    subscribers.add(setNow)
    if (subscribers.size === 1) {
      timer = setInterval(refresh, 60000)
      document.addEventListener('visibilitychange', refresh)
    }
    return () => {
      subscribers.delete(setNow)
      if (!subscribers.size) {
        clearInterval(timer)
        document.removeEventListener('visibilitychange', refresh)
      }
    }
  }, [])
  return now
}
