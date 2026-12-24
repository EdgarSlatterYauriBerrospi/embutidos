export { formatMoney } from './money.js'

export function formatCount(value, locale = 'es-PE') {
  return new Intl.NumberFormat(locale).format(value)
}
