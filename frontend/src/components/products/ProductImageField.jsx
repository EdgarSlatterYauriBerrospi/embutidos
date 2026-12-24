import { useRef, useState } from 'react'
import { Image as ImageIcon, Link2, Trash2, Upload } from 'lucide-react'
import { imageFileError, isUploadedImage, isSafeImageUrl } from '../../utils/productRules.js'
import ProductImage from './ProductImage.jsx'
import ProductFormField from './ProductFormField.jsx'

export default function ProductImageField({ values, disabled, onChange, error }) {
  const { imageUrl, imageFile, name } = values
  const [upload, setUpload] = useState(!isSafeImageUrl(imageUrl))
  const [dragging, setDragging] = useState(false)
  const [warning, setWarning] = useState('')
  const input = useRef(null)
  const hasImage = Boolean(imageFile || imageUrl)

  function select(files) {
    if (disabled || !files.length) return
    const issue = files.length > 1 ? 'Selecciona una sola imagen.' : imageFileError(files[0])
    setWarning(issue)
    if (!issue) onChange('imageFile', files[0])
  }

  function remove() {
    setWarning('')
    onChange('imageUrl', '')
  }

  function option(value, label, icon) {
    return <button type="button" aria-pressed={upload === value} onClick={() => { setUpload(value); setWarning('') }}
      className={`flex min-h-11 items-center justify-center gap-2 rounded-lg text-sm font-semibold transition-colors ${upload === value ? 'bg-[#7a2638] text-white' : 'text-stone-600 hover:bg-white'}`}>
      {icon}{label}
    </button>
  }

  return (
    <fieldset disabled={disabled} className="min-w-0 space-y-4 rounded-2xl border border-stone-200 bg-white p-4 sm:p-6">
      <legend className="sr-only">Imagen del producto</legend>
      <div className="flex items-center justify-between gap-2">
        <h2 className="flex items-center gap-2 text-sm font-semibold text-stone-800"><ImageIcon size={18} className="text-[#7a2638]" />Imagen del producto</h2>
        <span className="text-xs text-stone-500">Opcional</span>
      </div>
      <div className="grid grid-cols-2 gap-1 rounded-xl bg-stone-100 p-1">
        {option(true, 'Subir', <Upload size={17} />)}
        {option(false, 'URL', <Link2 size={17} />)}
      </div>
      {hasImage && <ProductImage file={imageFile} imageUrl={imageUrl} name={name} preview className="h-48 w-full sm:h-60" />}
      {upload ? <>
        <input ref={input} hidden type="file" accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
          onChange={(event) => { select(event.target.files); event.target.value = '' }} />
        <button type="button" onClick={() => input.current.click()}
          onDragOver={(event) => { event.preventDefault(); setDragging(true) }}
          onDragLeave={() => setDragging(false)}
          onDrop={(event) => { event.preventDefault(); setDragging(false); select(event.dataTransfer.files) }}
          className={`flex w-full flex-col items-center gap-2 rounded-xl border-2 border-dashed px-3 text-center text-[#7a2638] transition-colors hover:border-[#7a2638] ${hasImage ? 'py-3' : 'py-7'} ${dragging ? 'border-[#7a2638] bg-[#f0e6d8]' : 'border-stone-300 bg-stone-50'}`}>
          <span className="pointer-events-none flex items-center gap-2 text-sm font-semibold"><Upload size={19} />{hasImage ? 'Reemplazar imagen' : 'Seleccionar imagen'}</span>
          <span className="pointer-events-none hidden text-xs text-stone-600 sm:block">o arrastra una imagen aquí</span>
          <span className="pointer-events-none text-xs text-stone-500">JPG, JPEG, PNG o WebP · Máximo 5 MB</span>
        </button>
        {(warning || error) && <p role="alert" className="text-sm text-red-900">{warning || error}</p>}
      </> : <ProductFormField name="imageUrl" label={imageFile || isUploadedImage(imageUrl) ? 'Reemplazar con una URL' : 'URL de la imagen'}
        type="url" maxLength={2048} placeholder="https://…" value={isUploadedImage(imageUrl) ? '' : imageUrl}
        error={error} onChange={onChange} />}
      {hasImage && <div className="flex items-center justify-between gap-2">
        <span className="min-w-0 truncate text-xs text-stone-500">{imageFile?.name || (isUploadedImage(imageUrl) ? 'Imagen guardada' : 'Imagen por URL')}</span>
        <button type="button" onClick={remove} className="flex min-h-11 shrink-0 items-center gap-2 rounded-lg px-2 text-sm font-medium text-red-900 hover:bg-red-50"><Trash2 size={16} />Quitar imagen</button>
      </div>}
    </fieldset>
  )
}
