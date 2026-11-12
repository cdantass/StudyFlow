import { useContext } from 'react'
import type { User } from '../api/types'
import { AuthContext } from './context'

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth precisa estar dentro de <AuthProvider>')
  return ctx
}

/** Para telas protegidas: garante que há um usuário logado. */
export function useUser(): User {
  const { user } = useAuth()
  if (!user) throw new Error('Tela protegida renderizada sem usuário')
  return user
}