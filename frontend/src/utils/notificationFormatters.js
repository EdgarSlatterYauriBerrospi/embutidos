import { formatMoney } from './money.js'
import { localDatePlusDays, localDateIso } from './expirationRules.js'
import { toLocalDateKey, compareTimestamps } from './dateTime.js'

export const NOTIFICATION_LABELS = {
  SALE_REGISTERED: 'Venta registrada',
  EMPLOYEE_REGISTERED: 'Nuevo empleado',
  LOW_STOCK: 'Stock bajo',
  EXPIRING_BATCH: 'Próximo vencimiento',
  EXPIRED_BATCH: 'Producto vencido',
  STOCK_ADJUSTMENT: 'Ajuste de stock',
  PURCHASE_REGISTERED: 'Mercadería recibida',
  SALE_CANCELLED: 'Venta anulada',
}

export function notificationLabel(type) {
  return NOTIFICATION_LABELS[type] ?? 'Notificación'
}

export function sortNotificationsNewestFirst(notifications) {
  return [...notifications].sort((left, right) => compareTimestamps(right.createdAt, left.createdAt))
}

export function notificationTitle(item) {
  const title = notificationLabel(item.type)
  return item.amount == null ? title : title + ' · ' + formatMoney(item.amount)
}

export function notificationGroups(items, now = new Date()) {
  const today = localDateIso(now)
  const yesterday = localDatePlusDays(-1, now)
  const groups = { Hoy: [], Ayer: [], Anteriores: [] }
  for (const item of items) {
    const date = toLocalDateKey(item.createdAt)
    groups[date === today ? 'Hoy' : date === yesterday ? 'Ayer' : 'Anteriores'].push(item)
  }
  return Object.entries(groups).filter(([, rows]) => rows.length)
}

export function notificationDestination({ type, targetPath }, role) {
  const admin = role === 'ADMIN'
  if (['SALE_REGISTERED', 'SALE_CANCELLED'].includes(type) && /^\/sales\/\d+$/.test(targetPath)) return targetPath
  if (['LOW_STOCK', 'STOCK_ADJUSTMENT', 'EXPIRING_BATCH', 'EXPIRED_BATCH'].includes(type)
    && /^\/stock\/\d+(#batch-\d+)?$/.test(targetPath)) return targetPath
  if (admin && type === 'PURCHASE_REGISTERED' && /^\/purchases\/\d+$/.test(targetPath)) return targetPath
  if (admin && type === 'EMPLOYEE_REGISTERED' && /^\/users\/\d+\/edit$/.test(targetPath)) return targetPath
  return '/notifications'
}
