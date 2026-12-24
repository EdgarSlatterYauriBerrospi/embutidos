export const emptyProductForm = {
  name: '', description: '', price: '', minimumStock: '', imageUrl: '',
}

export function canManageProducts(user) {
  return user?.role === 'ADMIN'
}

export function isLowStock(product) {
  return product.stock <= product.minimumStock
}

function searchable(value) {
  return (value ?? '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase()
}

export function filterProducts(products, query) {
  const term = searchable(query.trim())
  return products.filter((product) => searchable(`${product.name} ${product.description ?? ''}`).includes(term))
}

export function isSafeImageUrl(value) {
  if (!value) return false
  try {
    return ['http:', 'https:'].includes(new URL(value).protocol)
  } catch {
    return false
  }
}

export function isUploadedImage(value) {
  return typeof value === 'string' && /^\/api\/products\/[1-9]\d*\/image(?:\?v=[a-f0-9-]{36})?$/.test(value)
}

export function imageFileError(file) {
  if (!file?.size) return 'Selecciona una imagen que no esté vacía.'
  if (file.size > 5 * 1024 * 1024) return 'La imagen no puede superar los 5 MB.'
  const extension = file.name.split('.').pop().toLowerCase()
  const format = extension === 'jpg' ? 'jpeg' : extension
  if (!['jpeg', 'png', 'webp'].includes(format) || (file.type && file.type !== `image/${format}`)) {
    return 'Elige una imagen JPG, JPEG, PNG o WebP.'
  }
  return ''
}

export function validateProduct(values) {
  const errors = {}
  if (!values.name.trim()) errors.name = 'Ingresa el nombre del producto.'
  if (!/^\d{1,10}(\.\d{1,2})?$/.test(String(values.price)) || Number(values.price) <= 0) {
    errors.price = 'Ingresa un precio mayor que cero, con hasta 10 dígitos enteros y 2 decimales.'
  }
  const minimumStock = String(values.minimumStock)
  if (!/^\d+$/.test(minimumStock) || !Number.isInteger(Number(minimumStock)) || Number(minimumStock) > 2147483647) {
    errors.minimumStock = 'Ingresa una cantidad entera entre 0 y 2147483647.'
  }
  const imageUrl = values.imageUrl.trim()
  if (values.imageFile) {
    const error = imageFileError(values.imageFile)
    if (error) errors.imageUrl = error
  } else if (imageUrl && !isUploadedImage(imageUrl) && (!isSafeImageUrl(imageUrl) || imageUrl.length > 2048)) {
    errors.imageUrl = 'Usa una URL http o https de hasta 2048 caracteres.'
  }
  return errors
}

export function toProductRequest(values) {
  // Inventory is changed by purchases, batches, and sales; product writes only manage catalog data.
  return {
    name: values.name.trim(),
    description: values.description.trim() || null,
    price: String(values.price),
    minimumStock: Number(values.minimumStock),
    imageUrl: values.imageFile ? null : values.imageUrl.trim() || null,
  }
}

export function toProductForm(product) {
  return Object.fromEntries(Object.keys(emptyProductForm).map((key) => [key, String(product[key] ?? '')]))
}
