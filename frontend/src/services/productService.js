import api from './api.js'
import { isUploadedImage, toProductRequest } from '../utils/productRules.js'

const endpoint = '/api/products'

function productBody(values) {
  const product = toProductRequest(values)
  if (!values.imageFile) return product
  const body = new FormData()
  body.append('product', new Blob([JSON.stringify(product)], { type: 'application/json' }))
  body.append('image', values.imageFile)
  return body
}

export async function getProductImage(path, signal) {
  if (!isUploadedImage(path)) throw new Error('La ruta de la imagen no es válida.')
  const { data } = await api.get(path, { responseType: 'blob', headers: { Accept: 'image/jpeg' }, signal })
  if (data.type !== 'image/jpeg') throw new Error('La respuesta de imagen no es válida.')
  return data
}

export async function getAllProducts() {
  const { data } = await api.get(endpoint)
  if (!Array.isArray(data)) throw new Error('La respuesta de productos no es válida.')
  return data
}

export async function getProductById(id) {
  const { data } = await api.get(`${endpoint}/${encodeURIComponent(id)}`)
  return data
}

export async function createProduct(data) {
  const response = await api.post(endpoint, productBody(data))
  return response.data
}

export async function updateProduct(id, data) {
  const response = await api.put(`${endpoint}/${encodeURIComponent(id)}`, productBody(data))
  return response.data
}

export async function deactivateProduct(id) {
  await api.patch(`${endpoint}/${encodeURIComponent(id)}/deactivate`)
}
