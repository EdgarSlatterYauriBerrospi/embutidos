import { AlertTriangle, Bell, CalendarClock, PackageMinus, PackagePlus, CircleX, ShoppingBag, UserRoundPlus } from 'lucide-react'
import { formatLocalDateTime, formatRelativeTime } from '../../utils/dateTime.js'
import { notificationTitle } from '../../utils/notificationFormatters.js'
import ProductImage from '../products/ProductImage.jsx'

const styles = {
  SALE_REGISTERED: [ShoppingBag, 'bg-emerald-100 text-emerald-800'],
  SALE_CANCELLED: [CircleX, 'bg-red-100 text-red-800'],
  LOW_STOCK: [PackageMinus, 'bg-amber-100 text-amber-900'],
  EXPIRING_BATCH: [CalendarClock, 'bg-orange-100 text-orange-800'],
  EXPIRED_BATCH: [AlertTriangle, 'bg-red-100 text-red-800'],
  PURCHASE_REGISTERED: [PackagePlus, 'bg-blue-100 text-blue-800'],
  EMPLOYEE_REGISTERED: [UserRoundPlus, 'bg-purple-100 text-purple-800'],
}

export default function NotificationItem({ item, compact, onOpen, disabled, now }) {
  const [Icon, tone] = styles[item.type] ?? [Bell, 'bg-[#f6e9ec] text-[#7a2638]']
  return <button type="button" onClick={() => onOpen(item)} disabled={disabled}
    className={`flex w-full min-w-0 items-start gap-3 px-4 py-3.5 text-left transition-colors hover:bg-stone-50 active:bg-[#f5e8eb] sm:px-5 ${item.read ? 'bg-white' : 'bg-[#fff9f9]'}`}>
    {item.imageUrl ? <span className="relative shrink-0">
      <ProductImage imageUrl={item.imageUrl} className="size-10" />
      <span className={`absolute -right-1 -bottom-1 grid size-5 place-items-center rounded-full ring-2 ring-white ${tone}`}><Icon size={13} /></span>
    </span> : <span className={`grid size-10 shrink-0 place-items-center rounded-full ${tone}`}><Icon size={19} /></span>}
    <span className="min-w-0 flex-1 wrap-anywhere">
      <span className={`block text-sm text-stone-900 ${item.read ? 'font-normal' : 'font-semibold'}`}>{notificationTitle(item)}</span>
      <span className={`mt-0.5 text-[13px] leading-5 text-stone-600 ${compact ? 'line-clamp-2' : 'block'}`}>{item.message}</span>
      <time dateTime={item.createdAt} title={formatLocalDateTime(item.createdAt)} className="mt-1 block text-xs text-stone-500">{formatRelativeTime(item.createdAt, now)}</time>
    </span>
    {!item.read && <span className="mt-1.5 size-2 shrink-0 rounded-full bg-[#7a2638]"><span className="sr-only">No leída</span></span>}
  </button>
}
