import { Link } from 'react-router-dom'
import { Store, UserRound } from 'lucide-react'
import useAuth from '../hooks/useAuth.js'
import MobileProfile from './MobileProfile.jsx'
import LogoutButton from './LogoutButton.jsx'
import NotificationBell from './notifications/NotificationBell.jsx'

export default function MainHeader({ className = '', showNotifications = false }) {
  const { user } = useAuth()

  return (
    <header className={`sticky top-0 z-20 border-b border-stone-200 bg-white ${className}`}>
      <div className="mx-auto flex max-w-7xl min-h-14 items-center justify-between gap-2 px-3 lg:py-4 sm:px-6 lg:px-8">
        <Link to="/dashboard" className="inline-flex min-h-11 w-fit items-center gap-2 lg:gap-3 rounded-lg">
          <Store size={22} strokeWidth={1.6} aria-hidden="true" className="text-red-900 lg:hidden" />
          <span className="text-base font-semibold sm:text-lg tracking-tight">Embutidos Cáceres</span>
        </Link>
        <div className="flex min-w-0 items-center justify-between gap-3 sm:max-w-sm sm:gap-5">
          {showNotifications && <div className="hidden md:block"><NotificationBell /></div>}
          {user && <MobileProfile user={user} />}
          <div className="hidden min-w-0 items-center gap-2 lg:flex">
            <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-[#f7f5f0] text-stone-500">
              <UserRound size={18} aria-hidden="true" />
            </span>
            <span title={user?.name} className="truncate text-sm font-medium text-stone-700">{user?.name}</span>
          </div>
          <div className="hidden shrink-0 lg:block"><LogoutButton /></div>
        </div>
      </div>
    </header>
  )
}
