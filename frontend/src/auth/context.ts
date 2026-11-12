import { createContext } from 'react'
import type { NewUser, User } from '../api/types'

export interface AuthValue {
  user: User | null
  /** true enquanto o token salvo está sendo validado em /users/me */
  loading: boolean
  login: (email: string, password: string) => Promise<void>
  register: (data: NewUser) => Promise<void>
  signOut: () => void
}

export const AuthContext = createContext<AuthValue | null>(null)