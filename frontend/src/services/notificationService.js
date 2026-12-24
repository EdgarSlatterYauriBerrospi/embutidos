import api from './api.js'

const endpoint = '/api/notifications'

export async function getNotifications() {
  const { data } = await api.get(endpoint)
  if (!Array.isArray(data)) throw new Error('La respuesta de notificaciones no es válida.')
  return data
}

export async function markNotificationAsRead(id) {
  const { data } = await api.patch(`${endpoint}/${encodeURIComponent(id)}/read`)
  return data
}

export async function markAllNotificationsAsRead() {
  await api.patch(`${endpoint}/read-all`)
}

export async function getInbox({ size = 20, before, unread = false, signal } = {}) {
  const { data } = await api.get(endpoint + '/inbox', { params: { size, before, unread }, signal })
  if (!Array.isArray(data?.items) || ![data.unread, data.unseen, data.through].every(Number.isSafeInteger)) {
    throw new Error('Respuesta de notificaciones no válida.')
  }
  return data
}

export async function acknowledgeInbox(through) {
  await api.patch(endpoint + '/seen', null, { params: { through } })
}
