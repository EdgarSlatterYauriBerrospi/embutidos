import { EXPIRATION_FILTERS } from '../../utils/expirationRules.js'

export default function ExpirationFilters({ value, onChange }) {
  return <div role="group" aria-label="Filtrar lotes por vencimiento" className="grid grid-cols-6 gap-2 sm:flex sm:flex-wrap pb-1">
    {EXPIRATION_FILTERS.map((filter) => <button key={filter.id} type="button" aria-pressed={value === filter.id} onClick={() => onChange(filter.id)} className={`col-span-2 min-h-11 nth-[n+4]:col-span-3 shrink-0 rounded-full border px-1 text-xs sm:px-4 sm:text-sm font-semibold transition-colors ${value === filter.id ? 'border-[#7a2638] bg-[#7a2638] text-white' : 'border-stone-200 bg-white text-stone-700 hover:border-[#7a2638]/40'}`}>{filter.label}</button>)}
  </div>
}
