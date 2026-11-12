import { Navigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import Layout from './Layout'
import { Spinner } from './ui'

export default function RequireAuth() {
  const { user, loading } = useAuth()

  if (loading)
    return (
      <div className="flex min-h-screen items-center justify-center">
        <Spinner label="Carregando" />
      </div>
    )

  return user ? <Layout /> : <Navigate to="/entrar" replace />
}