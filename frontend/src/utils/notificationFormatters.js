import { compareTimestamps } from './dateTime.js'

export const NOTIFICATION_LABELS = {
  LOW_STOCK: 'Stock bajo',
  EXPIRING_BATCH: 'Próximo a vencer',
  EXPIRED_BATCH: 'Lote vencido',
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
