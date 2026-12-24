import { useEffect, useRef, useState } from 'react'
import { LoaderCircle, Package } from 'lucide-react'
import { isSafeImageUrl, isUploadedImage } from '../../utils/productRules.js'
import { getProductImage } from '../../services/productService.js'

// Share pending and completed downloads only while the image is mounted.
const downloads = new Map()

function acquire(path) {
  let entry = downloads.get(path)
  if (!entry) {
    const controller = new AbortController()
    entry = { controller, users: 0, blob: getProductImage(path, controller.signal) }
    downloads.set(path, entry)
  }
  entry.users++
  return {
    blob: entry.blob,
    release() {
      if (--entry.users === 0) {
        entry.controller.abort()
        downloads.delete(path)
      }
    },
  }
}

function ImagePreview({ path, file, name, className, preview }) {
  const container = useRef(null)
  const [source, setSource] = useState(() => isSafeImageUrl(path) ? path : '')
  const [status, setStatus] = useState(file || path ? 'loading' : 'empty')

  useEffect(() => {
    if (!file && !isUploadedImage(path)) return
    let active = true
    let download
    let objectUrl
    async function load() {
      try {
        if (!active || download) return
        if (!file) download = acquire(path)
        const blob = file || await download.blob
        if (!active) return
        objectUrl = URL.createObjectURL(blob)
        setSource(objectUrl)
      } catch {
        if (active) setStatus('failed')
      }
    }
    let observer
    if (preview || !window.IntersectionObserver) {
      load()
    } else {
      observer = new IntersectionObserver(([entry]) => {
        if (entry.isIntersecting) {
          observer.disconnect()
          load()
        }
      }, { rootMargin: '200px' })
      observer.observe(container.current)
    }
    return () => {
      observer?.disconnect()
      active = false
      download?.release()
      if (objectUrl) URL.revokeObjectURL(objectUrl)
    }
  }, [file, path, preview])

  return (
    <div ref={container} className={`relative flex shrink-0 items-center justify-center overflow-hidden rounded-xl bg-[#f0e6d8] text-[#a7816d] ${className}`}>
      {status === 'loading' && <LoaderCircle aria-label="Cargando imagen" className="absolute animate-spin motion-reduce:animate-none" />}
      {source && status !== 'failed' && <img src={source} alt={name} loading={preview ? 'eager' : 'lazy'}
        referrerPolicy="no-referrer" onLoad={() => setStatus('ready')} onError={() => setStatus('failed')}
        className={`relative size-full ${preview ? 'object-contain' : 'object-cover'}`} />}
      {(status === 'failed' || status === 'empty') && (preview && status === 'failed'
        ? <span className="p-3 text-center text-sm text-stone-700">No se pudo mostrar la imagen.</span>
        : <Package size={30} strokeWidth={1.4} aria-hidden="true" />)}
    </div>
  )
}

export default function ProductImage({ imageUrl, file, name = '', className = 'size-20', preview = false }) {
  const path = isSafeImageUrl(imageUrl) || isUploadedImage(imageUrl) ? imageUrl : ''
  return <ImagePreview key={file ? `${file.name}-${file.lastModified}-${file.size}` : path}
    path={path} file={file} name={name} className={className} preview={preview} />
}
