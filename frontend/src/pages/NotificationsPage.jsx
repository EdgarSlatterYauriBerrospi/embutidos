import { ArrowLeft } from 'lucide-react'
import { Link } from 'react-router-dom'
import useInbox from '../hooks/useInbox.js'
import InboxContent, { ReadAll } from '../components/notifications/InboxContent.jsx'

export default function NotificationsPage() {
  const inbox = useInbox()
  return <div className="mx-auto max-w-3xl space-y-4">
    <div className="flex flex-wrap items-center justify-between gap-x-3">
      <div className="flex items-center gap-3">
        <Link aria-label="Volver al inicio" to="/dashboard" className="grid size-11 place-items-center rounded-xl border border-stone-200 bg-white"><ArrowLeft size={18} /></Link>
        <h1 className="text-2xl font-semibold tracking-tight">Notificaciones</h1>
      </div>
      <ReadAll inbox={inbox} />
    </div>
    <div role="group" aria-label="Filtrar notificaciones" className="flex gap-2">
      {[false, true].map(value => <button key={String(value)} type="button" disabled={inbox.busy}
        aria-pressed={inbox.unreadOnly === value} onClick={() => inbox.filter(value)}
        className="min-h-11 rounded-full border border-stone-200 bg-white px-4 text-sm font-medium aria-pressed:border-[#7a2638] aria-pressed:bg-[#7a2638] aria-pressed:text-white">
        {value ? 'No leídas (' + inbox.unread + ')' : 'Todas'}
      </button>)}
    </div>
    <InboxContent inbox={inbox} />
  </div>
}
