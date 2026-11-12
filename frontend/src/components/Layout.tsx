import { Link, Outlet } from 'react-router-dom'
import { useUser, useAuth } from '../auth/useAuth'
import { Button } from './ui'

export default function Layout() {
  const user = useUser()
  const { signOut } = useAuth()

  return (
    <div className="min-h-screen">
      <header className="border-b border-rule bg-sheet">
        <div className="mx-auto flex max-w-4xl items-center justify-between gap-4 px-4 py-3">
          <Link to="/" className="text-lg font-bold tracking-tight">
            StudyFlow
          </Link>
          <div className="flex items-center gap-2 text-sm text-ink-soft">
            <span>{user.name}</span>
            <Button variant="ghost" onClick={signOut}>
              Sair
            </Button>
          </div>
        </div>
      </header>
      <main className="mx-auto max-w-4xl px-4 py-8">
        <Outlet />
      </main>
    </div>
  )
}