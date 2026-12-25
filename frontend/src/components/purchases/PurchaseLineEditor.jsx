import { Minus, Plus, Trash2 } from 'lucide-react'
import ProductImage from '../products/ProductImage.jsx'
import { formatProductPrice } from '../../utils/productFormatters.js'
import { formatUnitCost } from '../../utils/money.js'
import { presentations, purchasePreview, purchaseLineSubtotal } from '../../utils/purchaseRules.js'

const inputClass = 'min-h-11 w-full rounded-xl border border-stone-300 bg-white px-3 text-base outline-none focus:border-[#7a2638] focus:ring-2 focus:ring-[#7a2638]/10 disabled:bg-stone-100'

export default function PurchaseLineEditor({ line, product, index, busy, onUpdate, onQuantityChange, onRemove }) {
  const preview = purchasePreview(line)
  const individual = line.presentation === 'UNIT'
  const label = presentations[line.presentation].toLowerCase()
  const subtotal = line.unitCost !== '' && Number.isFinite(purchaseLineSubtotal(line)) ? formatProductPrice(purchaseLineSubtotal(line)) : '—'
  return <article className="rounded-2xl border border-stone-200 bg-white p-4 sm:p-5">
    <div className="flex items-center gap-3"><ProductImage imageUrl={product?.imageUrl} name={product?.name} className="size-14" /><div className="min-w-0 flex-1"><h3 className="truncate text-sm font-semibold text-stone-900">{product?.name ?? `Producto #${line.productId}`}</h3><p className="text-xs text-stone-500">Ingreso #{index + 1}</p></div><button type="button" onClick={onRemove} disabled={busy} aria-label={`Quitar ingreso ${index + 1}`} className="flex size-11 shrink-0 items-center justify-center rounded-xl text-[#7a2638] hover:bg-red-50 disabled:opacity-50"><Trash2 size={18} aria-hidden="true" /></button></div>
    <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2">
      <label className="text-xs font-medium text-stone-600">Presentación
        <select className={inputClass + ' mt-1 text-stone-900'} disabled={busy}
          value={line.presentation} onChange={event => onUpdate('presentation', event.target.value)}>
          {Object.entries(presentations).map(([value, name]) => <option key={value} value={value}>{name}</option>)}
        </select>
      </label>
      {!individual && <label className="text-xs font-medium text-stone-600">Unidades por {label}
        <input className={inputClass + ' mt-1 text-stone-900'} type="number" inputMode="numeric" min="1"
          step="1" required disabled={busy} value={line.unitsPerPackage}
          onChange={event => onUpdate('unitsPerPackage', event.target.value)} />
      </label>}
      <div><label htmlFor={`purchase-quantity-${line.key}`} className="mb-1 block text-xs font-medium text-stone-600">{individual ? 'Cantidad' : 'Cantidad de ' + label + 's'}</label><div className="flex items-center gap-1"><button type="button" onClick={() => onQuantityChange(-1)} disabled={busy || Number(line.quantity) <= 1} aria-label={`Reducir cantidad del ingreso ${index + 1}`} className="flex size-11 shrink-0 items-center justify-center rounded-lg border border-stone-200 disabled:opacity-40"><Minus size={16} aria-hidden="true" /></button><input id={`purchase-quantity-${line.key}`} type="number" inputMode="numeric" min="1" max="2147483647" step="1" required value={line.quantity} onChange={(event) => onUpdate('quantity', event.target.value)} disabled={busy} className={`${inputClass} min-w-0 px-1 text-center tabular-nums`} /><button type="button" onClick={() => onQuantityChange(1)} disabled={busy || Number(line.quantity) >= 2147483647} aria-label={`Aumentar cantidad del ingreso ${index + 1}`} className="flex size-11 shrink-0 items-center justify-center rounded-lg border border-stone-200 disabled:opacity-40"><Plus size={16} aria-hidden="true" /></button></div></div>
      <div><label htmlFor={`purchase-cost-${line.key}`} className="mb-1 block text-xs font-medium text-stone-600">{individual ? 'Costo unitario' : 'Costo por ' + label}</label><input id={`purchase-cost-${line.key}`} type="number" inputMode="decimal" min={individual ? 0 : 0.01} step="0.01" required value={line.unitCost} onChange={(event) => onUpdate('unitCost', event.target.value)} disabled={busy} placeholder="0.00" className={`${inputClass} tabular-nums`} /></div>
      <div><label htmlFor={`purchase-entry-${line.key}`} className="mb-1 block text-xs font-medium text-stone-600">Fecha de ingreso</label><input id={`purchase-entry-${line.key}`} type="date" required value={line.entryDate} onChange={(event) => onUpdate('entryDate', event.target.value)} disabled={busy} className={inputClass} /></div>
      <div><label htmlFor={`purchase-expiry-${line.key}`} className="mb-1 block text-xs font-medium text-stone-600">Vencimiento</label><input id={`purchase-expiry-${line.key}`} type="date" required value={line.expirationDate} onChange={(event) => onUpdate('expirationDate', event.target.value)} disabled={busy} className={inputClass} /></div>
    </div>
    <dl aria-live="polite" className="mt-4 grid gap-2 rounded-xl bg-[#7a2638]/5 p-3 text-sm text-[#7a2638] tabular-nums">
      <div className="flex flex-wrap justify-between gap-1"><dt>Unidades recibidas</dt><dd>{preview?.units ?? '—'}</dd></div>
      {!individual && <div className="flex flex-wrap justify-between gap-1"><dt>Costo unitario</dt>
        <dd>{preview && line.unitCost ? formatUnitCost(preview.unitCost) : '—'}</dd></div>}
      <div className="flex flex-wrap justify-between gap-1 font-semibold"><dt>Subtotal</dt><dd>{subtotal}</dd></div>
    </dl>
  </article>
}
