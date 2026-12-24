export const BUSINESS_ZONE = 'America/Lima'
const unavailable = 'Fecha no disponible'
const calendar = new Intl.DateTimeFormat('en-CA', {
  timeZone: BUSINESS_ZONE, year: 'numeric', month: '2-digit', day: '2-digit',
})
const clock = new Intl.DateTimeFormat('en-US', {
  timeZone: BUSINESS_ZONE, hour: '2-digit', minute: '2-digit', hour12: true,
})

export function parseLocalDateTime(value) {
  if (typeof value === 'string') {
    // Legacy offset-free API timestamps follow the UTC storage convention.
    if (!/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2}(\.\d+)?)?(Z|[+-]\d{2}:\d{2})?$/.test(value)) return null
    if (!/(Z|[+-]\d{2}:\d{2})$/.test(value)) value += 'Z'
  } else if (!(value instanceof Date) && typeof value !== 'number') return null
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? null : date
}

export function compareTimestamps(left, right) {
  return (parseLocalDateTime(left)?.getTime() ?? 0) - (parseLocalDateTime(right)?.getTime() ?? 0)
}

export function toLocalDateKey(value) {
  const date = parseLocalDateTime(value)
  if (!date) return null
  const parts = Object.fromEntries(calendar.formatToParts(date).map(part => [part.type, part.value]))
  return [parts.year, parts.month, parts.day].join('-')
}

// UTC midnight is only a calendar arithmetic anchor, never a display instant.
export function calendarDay(key) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(key)) return null
  const date = new Date(key + 'T00:00:00Z')
  return Number.isFinite(date.getTime()) && date.toISOString().startsWith(key) ? date.getTime() : null
}

export function formatLocalDate(value) {
  return calendarDay(value) === null ? unavailable : value.split('-').reverse().join('/')
}

export function dateTimeParts(value) {
  const date = parseLocalDateTime(value)
  return date
    ? { date: formatLocalDate(toLocalDateKey(date)), time: clock.format(date) }
    : { date: unavailable, time: 'Hora no disponible' }
}

export function formatLocalDateTime(value) {
  const { date, time } = dateTimeParts(value)
  return date === unavailable ? unavailable : date + ' ' + time
}

export function formatRelativeTime(value, now = new Date()) {
  const date = parseLocalDateTime(value)
  const reference = parseLocalDateTime(now)
  if (!date || !reference) return unavailable
  const minutes = Math.floor((reference - date) / 60000)
  if (minutes < 0) return formatLocalDateTime(date)
  if (minutes < 1) return 'Ahora'
  if (minutes < 60) return 'Hace ' + minutes + (minutes === 1 ? ' minuto' : ' minutos')
  const days = (calendarDay(toLocalDateKey(reference)) - calendarDay(toLocalDateKey(date))) / 86400000
  if (days === 1) return 'Ayer'
  if (days > 1) return 'Hace ' + days + ' días'
  const hours = Math.floor(minutes / 60)
  return 'Hace ' + hours + (hours === 1 ? ' hora' : ' horas')
}
