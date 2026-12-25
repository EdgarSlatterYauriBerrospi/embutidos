const soles = new Intl.NumberFormat('es-PE', {
  style: 'currency', currency: 'PEN', minimumFractionDigits: 2, maximumFractionDigits: 2,
})

export function formatMoney(value) {
  return soles.format(value)
}

const unitCost = new Intl.NumberFormat('es-PE', {
  style: 'currency', currency: 'PEN', minimumFractionDigits: 2, maximumFractionDigits: 12,
})

export function formatUnitCost(value) {
  return unitCost.format(value)
}
