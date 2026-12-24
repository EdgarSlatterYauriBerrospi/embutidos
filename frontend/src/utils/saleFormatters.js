import { formatProductPrice } from './productFormatters.js'

export const formatSaleMoney = formatProductPrice

export { dateTimeParts as formatSaleDateTime } from './dateTime.js'

export function registeredByLabel(sale, user) {
  return sale.userId === user?.userId ? user.name : `Usuario #${sale.userId}`
}
