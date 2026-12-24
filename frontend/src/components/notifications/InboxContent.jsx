import { CheckCheck, Bell } from 'lucide-react'
import useCurrentTime from '../../hooks/useCurrentTime.js'
import { notificationGroups } from '../../utils/notificationFormatters.js'
import NotificationItem from './NotificationItem.jsx'

export function ReadAll({ inbox }) {
  if (!inbox.unread) return null
  return <button type="button" disabled={inbox.busy || inbox.loading} onClick={() => inbox.update()}
    className="inline-flex min-h-11 items-center gap-1.5 rounded-lg text-xs font-semibold text-[#7a2638] hover:underline disabled:opacity-60">
    <CheckCheck size={16} />Marcar todas como leídas
  </button>
}

export default function InboxContent({ inbox, compact = false }) {
  const { items, busy, error, loading, reload, update, more, hasMore } = inbox
  const now = useCurrentTime()
  const groups = compact ? [['', items]] : notificationGroups(items, now)

  return <>
    {error && <div role="alert" className="bg-amber-50 px-4 py-3 text-sm text-amber-900">
      {error} <button type="button" className="min-h-11 font-semibold underline" onClick={reload}>Reintentar</button>
    </div>}
    {!loading && !error && !items.length && <div className="rounded-2xl bg-white px-4 py-8 text-center">
      <Bell size={24} className="mx-auto text-[#7a2638]" />
      <p className="mt-2 font-semibold">Todo al día</p>
      <p className="mt-1 text-sm text-stone-500">No tienes notificaciones pendientes.</p>
    </div>}
    {groups.map(([label, rows]) => <div key={label}>
      {label && <h2 className="mb-2 text-sm font-semibold text-stone-600">{label}</h2>}
      <div className={`divide-y divide-stone-100 ${compact ? '' : 'overflow-hidden rounded-2xl border border-stone-200'}`}>
        {rows.map(item => <NotificationItem key={item.id} item={item} now={now} compact={compact} disabled={busy || loading} onOpen={update} />)}
      </div>
    </div>)}
    {loading && <div role="status" className="space-y-4 rounded-xl bg-white p-4 motion-safe:animate-pulse">
      <span className="sr-only">Cargando notificaciones…</span>
      {[1, 2, 3].map(key => <div key={key} className="flex gap-3"><div className="size-10 rounded-full bg-stone-100" />
        <div className="flex-1 space-y-2"><div className="h-3 w-2/3 rounded bg-stone-200" /><div className="h-3 rounded bg-stone-100" /></div></div>)}
    </div>}
    {!compact && !loading && hasMore && <button type="button" disabled={busy} onClick={more}
      className="min-h-12 w-full rounded-xl border border-stone-200 bg-white text-sm font-semibold text-[#7a2638]">Cargar más</button>}
  </>
}
