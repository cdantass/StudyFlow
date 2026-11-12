import { useCallback, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { api } from '../api/client'
import type { NewUser, User } from '../api/types'
import { AuthContext } from './context'
import type { AuthValue } from './context'
import { clearToken, getToken, setToken, UNAUTHORIZED_EVENT } from './token'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState<boolean>(() => getToken() !== null)

  // Ao abrir o app com um token salvo, confirma que ele ainda vale.
  useEffect(() => {
    if (!getToken()) return
    let alive = true
    api.users
      .me()
      .then((me) => {
        if (alive) setUser(me)
      })
      .catch(() => {
        clearToken()
      })
      .finally(() => {
        if (alive) setLoading(false)
      })
    return () => {
      alive = false
    }
  }, [])

  // Token expirado em qualquer chamada: volta para a tela de login.
  useEffect(() => {
    const onUnauthorized = () => setUser(null)
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
  }, [])

  const login = useCallback(async (email: string, password: string) => {
    const token = await api.auth.login(email, password)
    setToken(token)
    try {
      setUser(await api.users.me())
    } catch (error) {
      clearToken()
      throw error
    }
  }, [])

  const register = useCallback(
    async (data: NewUser) => {
      await api.users.create(data)
      await login(data.email, data.password)
    },
    [login],
  )

    const signOut = useCallback(() => {
      clearToken()
      try {
        // Remove o id das sessões de chat deste navegador.
        Object.keys(localStorage)
          .filter((k) => k.startsWith('studyflow.chat'))
          .forEach((k) => localStorage.removeItem(k))
      } catch {
        /* armazenamento indisponível */
      }
      setUser(null)
    }, [])

  const value = useMemo<AuthValue>(
    () => ({ user, loading, login, register, signOut }),
    [user, loading, login, register, signOut],
  )

  return <AuthContext value={value}>{children}</AuthContext>
}