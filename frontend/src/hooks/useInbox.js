import { useCallback, useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import useAuth from './useAuth.js'
import useNotifications from './useNotifications.js'
import { getInbox, markAllNotificationsAsRead, markNotificationAsRead } from '../services/notificationService.js'
import { notificationDestination } from '../utils/notificationFormatters.js'

const initial = { items: [], unread: 0, loading: true, error: '', hasMore: false }

export default function useInbox(compact = false) {
  const { user } = useAuth()
  const navigate = useNavigate()
  const { preview, afterRead } = useNotifications()
  const [unreadOnly, setUnreadOnly] = useState(false)
  const [state, setState] = useState(initial)
  const [busy, setBusy] = useState(false)
  const request = useRef(null)

  const load = useCallback(async (before) => {
    request.current?.abort()
    const controller = new AbortController()
    request.current = controller
    const { signal } = controller
    setState(old => ({ ...old, error: '', loading: true }))
    try {
      const data = compact ? await preview(signal) : await getInbox({ before, unread: unreadOnly, signal })
      if (signal.aborted) return
      setState(old => ({ ...data, items: before ? [...old.items, ...data.items] : data.items, loading: false, error: '' }))
    } catch {
      if (!signal.aborted) setState(old => ({ ...old, loading: false, error: 'No se pudieron cargar las notificaciones.' }))
    }
  }, [compact, preview, unreadOnly])

  useEffect(() => {
    const timer = setTimeout(() => load(), 0)
    return () => {
      clearTimeout(timer)
      request.current?.abort()
    }
  }, [load])

  async function update(item) {
    if (busy || state.loading) return
    setBusy(true)
    try {
      if (item) {
        const saved = item.read ? item : await markNotificationAsRead(item.id)
        const destination = notificationDestination(saved, user.role)
        if (destination === '/notifications' && !compact) {
          await load()
        } else {
          navigate(destination)
        }
      } else {
        await markAllNotificationsAsRead()
        setState(old => ({ ...old, unread: 0, error: '', hasMore: !unreadOnly && old.hasMore,
          items: unreadOnly ? [] : old.items.map(row => ({ ...row, read: true, seen: true })) }))
      }
      afterRead(!item)
    } catch {
      setState(old => ({ ...old, error: 'No se pudo actualizar la notificación. Intenta nuevamente.' }))
    } finally {
      setBusy(false)
    }
  }

  function filter(value) {
    if (unreadOnly === value) return
    request.current?.abort()
    setState({ ...initial, unread: state.unread })
    setUnreadOnly(value)
  }

  return { ...state, busy, unreadOnly, filter, update, reload: () => load(), more: () => load(state.items.at(-1)?.id) }
}
