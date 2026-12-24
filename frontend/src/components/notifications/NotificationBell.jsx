import { useId, useLayoutEffect, useRef, useState } from 'react'
import { Bell, ChevronRight, X } from 'lucide-react'
import { Link } from 'react-router-dom'
import useNotifications from '../../hooks/useNotifications.js'
import useInbox from '../../hooks/useInbox.js'
import InboxContent, { ReadAll } from './InboxContent.jsx'
import './notifications.css'

function Preview({ trigger, dismiss }) {
  const inbox = useInbox(true)
  const dialog = useRef(null)
  const start = useRef(null)
  const title = useId()

  useLayoutEffect(() => {
    const element = dialog.current
    const button = trigger.current
    function place() {
      const rect = button.getBoundingClientRect()
      if (!rect.width) {
        element.close()
        return
      }
      element.style.setProperty('--bell-right', Math.max(12, window.innerWidth - rect.right) + 'px')
      element.style.setProperty('--bell-top', rect.bottom + 10 + 'px')
    }
    place()
    element.showModal()
    window.addEventListener('resize', place)
    return () => {
      window.removeEventListener('resize', place)
      element.close()
      button.focus({ preventScroll: true })
    }
  }, [trigger])

  function beginSwipe(event) {
    if (event.pointerType === 'mouse') return
    start.current = event.clientY
    event.currentTarget.setPointerCapture(event.pointerId)
  }

  return <dialog ref={dialog} aria-labelledby={title} className="notification-panel"
    onClose={event => { if (!event.currentTarget.open) dismiss() }}
    onClick={event => { if (event.target === dialog.current) dismiss() }}>
    <div className="flex min-w-0 flex-col">
      <div className="shrink-0 touch-pan-x border-b border-stone-100 px-4 pt-2 sm:px-5"
        onPointerDown={beginSwipe} onPointerCancel={() => { start.current = null }}
        onPointerUp={event => {
          if (start.current !== null && event.clientY - start.current > 50) dismiss()
          start.current = null
        }}>
        <div className="mx-auto mb-1 h-1 w-10 rounded-full bg-stone-300 md:hidden" />
        <div className="flex items-center justify-between">
          <h2 id={title} className="text-lg font-semibold tracking-tight text-[#48231f]">Notificaciones</h2>
          <button type="button" aria-label="Cerrar notificaciones" onClick={dismiss}
            className="notification-close -mr-2 grid size-11 place-items-center rounded-full text-stone-600 hover:bg-stone-100"><X size={19} /></button>
        </div>
        <ReadAll inbox={inbox} />
      </div>
      <div className="min-h-0 overflow-y-auto overscroll-contain"><InboxContent inbox={inbox} compact /></div>
      <Link to="/notifications" onClick={dismiss} className="flex min-h-14 shrink-0 items-center justify-center gap-1 border-t border-stone-100 text-sm font-semibold text-[#7a2638] hover:bg-red-50">
        Ver todas las notificaciones <ChevronRight size={16} />
      </Link>
    </div>
  </dialog>
}

export default function NotificationBell() {
  const { unseen } = useNotifications()
  const [open, setOpen] = useState(false)
  const trigger = useRef(null)
  return <>
    <button ref={trigger} type="button" aria-label={unseen ? 'Notificaciones, ' + unseen + ' nuevas' : 'Notificaciones'}
      aria-haspopup="dialog" aria-expanded={open} onClick={() => setOpen(true)}
      className="relative grid size-11 place-items-center rounded-full border border-stone-200 bg-white text-[#7a2638] hover:bg-stone-50">
      <Bell size={20} strokeWidth={1.8} />
      {unseen > 0 && <span className="absolute -top-1 -right-1 grid min-h-5 min-w-5 place-items-center rounded-full bg-[#7a2638] px-1 text-[11px] font-bold text-white ring-2 ring-white">{unseen > 99 ? '99+' : unseen}</span>}
    </button>
    {open && <Preview trigger={trigger} dismiss={() => setOpen(false)} />}
  </>
}
