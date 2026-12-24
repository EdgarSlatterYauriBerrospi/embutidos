import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useMatch } from 'react-router-dom'
import NotificationContext from './NotificationContext.js'
import { getInbox, acknowledgeInbox } from '../services/notificationService.js'

export default function NotificationProvider({ children }) {
  const dashboard = Boolean(useMatch('/dashboard'))
  const [unseen, setUnseen] = useState(0)
  const revision = useRef(0)
  const pending = useRef(false)

  const refresh = useCallback(async () => {
    if (pending.current || document.hidden) return
    const version = ++revision.current
    pending.current = true
    try {
      const data = await getInbox({ size: 0 })
      if (version === revision.current) setUnseen(data.unseen)
    } catch {
      // A failed background refresh must not erase the last confirmed count.
    } finally {
      if (version === revision.current) pending.current = false
    }
  }, [])

  const preview = useCallback(async (signal) => {
    const version = ++revision.current
    pending.current = true
    try {
      const data = await getInbox({ size: 3, signal })
      if (signal.aborted) return
      if (data.unseen) await acknowledgeInbox(data.through)
      if (version === revision.current) setUnseen(0)
      return data
    } finally {
      if (version === revision.current) pending.current = false
    }
  }, [])

  useEffect(() => {
    if (!dashboard) return
    const initial = setTimeout(refresh, 0)
    const interval = setInterval(refresh, 90000)
    window.addEventListener('focus', refresh)
    return () => {
      clearTimeout(initial)
      clearInterval(interval)
      window.removeEventListener('focus', refresh)
    }
  }, [dashboard, refresh])

  const afterRead = useCallback((all) => {
    // Invalidate a count request that began before the write committed.
    revision.current++
    pending.current = false
    if (all) setUnseen(0)
    return refresh()
  }, [refresh])

  const value = useMemo(() => ({ unseen, refresh, preview, afterRead }), [unseen, refresh, preview, afterRead])
  return <NotificationContext.Provider value={value}>{children}</NotificationContext.Provider>
}
