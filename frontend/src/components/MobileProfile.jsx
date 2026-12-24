import { useEffect, useRef, useState } from 'react'
import { UserRound } from 'lucide-react'
import LogoutButton from './LogoutButton.jsx'

export default function MobileProfile({ user }) {
  const [open, setOpen] = useState(false)
  const panel = useRef(null)
  const trigger = useRef(null)

  useEffect(() => {
    if (!open) return
    function dismiss(event) {
      if (!panel.current?.contains(event.target)) setOpen(false)
    }
    document.addEventListener('pointerdown', dismiss)
    return () => document.removeEventListener('pointerdown', dismiss)
  }, [open])

  return <div className="relative lg:hidden" ref={panel}
    onBlur={event => { if (!event.currentTarget.contains(event.relatedTarget)) setOpen(false) }}
    onKeyDown={event => {
      if (event.key === 'Escape') {
        setOpen(false)
        trigger.current.focus()
      }
    }}>
    <button ref={trigger} type="button" aria-label="Mi perfil" aria-expanded={open}
      onClick={() => setOpen(!open)}
      className="flex size-11 items-center justify-center rounded-full bg-[#f7f0e8] text-[#7a2638] ring-1 ring-inset ring-[#7a2638]/10">
      <UserRound size={21} />
    </button>
    {open && <div className="absolute right-0 top-full mt-2 max-h-[65dvh] w-60 overflow-y-auto rounded-2xl border border-stone-200 bg-white p-2 shadow-lg">
      <div className="mb-1 border-b border-stone-100 px-3 py-2">
        <p className="text-sm font-semibold wrap-anywhere">{user.name}</p>
        <p className="mt-1 text-xs text-stone-500">{user.role === 'ADMIN' ? 'Administrador' : 'Empleado'}</p>
      </div>
      <LogoutButton />
    </div>}
  </div>
}
