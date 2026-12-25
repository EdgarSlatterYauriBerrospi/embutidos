import { formatProductPrice } from './productFormatters.js'

export const formatSaleMoney = formatProductPrice

export { dateTimeParts as formatSaleDateTime } from './dateTime.js'

export function registeredByLabel(sale, user) {
  const ownName = user && String(sale.userId) === String(user.userId) ? user.name?.trim() : ''
  return sale.registeredByName?.trim() || ownName || 'Usuario no disponible'
}
