import { Clock3, UserRound, WalletCards } from 'lucide-react'
import { Link } from 'react-router-dom'
import ProductImage from '../products/ProductImage.jsx'
import { formatSaleDateTime, formatSaleMoney, registeredByLabel } from '../../utils/saleFormatters.js'
import { isSaleCancelled, paymentMethodLabel } from '../../utils/saleRules.js'

export default function SaleCard({ sale, user, employeeNumber, products, seller }) {
  const when = formatSaleDateTime(sale.saleDate)
  const cancelled = isSaleCancelled(sale)
  const saleLabel = user?.role === 'EMPLOYEE'
    ? employeeNumber ? `Mi venta #${employeeNumber}` : 'Mi venta'
    : `Venta #${sale.id}`
  const ids = [...new Set((sale.lines ?? []).map(line => String(line.productId)))]

  return <Link to={`/sales/${sale.id}`} className="flex h-full min-w-0 flex-col gap-3 rounded-2xl border border-stone-200 bg-white p-3 transition-colors hover:border-red-900/40 sm:p-4">
    <div className="flex flex-wrap items-start justify-between gap-1">
      <h2 className="text-sm font-semibold text-stone-800">{saleLabel}</h2>
      <strong className={`ml-auto text-right text-lg tabular-nums ${cancelled ? 'text-stone-500 line-through' : 'text-[#7a2638]'}`}>{formatSaleMoney(sale.total)}</strong>
    </div>
    <div className="flex flex-wrap items-center gap-1.5">
      {ids.slice(0, 4).map(id => {
        const product = products?.get(id)
        return <ProductImage key={id} imageUrl={product?.imageUrl} name={product?.name} className="size-10" />
      })}
      {ids.length > 4 && <span className="grid size-10 place-items-center rounded-xl bg-stone-100 text-xs font-semibold text-stone-700">+{ids.length - 4}</span>}
      {cancelled && <span className="rounded-full bg-red-100 px-2 py-1 text-xs font-semibold text-red-800">Anulada</span>}
    </div>
    <div className="mt-auto space-y-2 border-t border-stone-100 pt-3 text-xs text-stone-600">
      <p className="flex items-center gap-1.5"><Clock3 size={14} />{when.date} · {when.time}</p>
      <div className="flex flex-wrap justify-between gap-2">
        <p className="flex items-center gap-1.5"><WalletCards size={14} />{paymentMethodLabel(sale.paymentMethod)}</p>
        <p className="flex min-w-0 items-center gap-1.5 wrap-anywhere"><UserRound className="shrink-0" size={14} />{seller || registeredByLabel(sale, user)}</p>
      </div>
    </div>
  </Link>
}
