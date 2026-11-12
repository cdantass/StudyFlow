const KEY = 'studyflow.token'

export function getToken(): string | null {
  try {
    return localStorage.getItem(KEY)
  } catch {
    return null
  }
}

export function setToken(token: string) {
  try {
    localStorage.setItem(KEY, token)
  } catch {
    /* armazenamento indisponível */
  }
}

export function clearToken() {
  try {
    localStorage.removeItem(KEY)
  } catch {
    /* armazenamento indisponível */
  }
}

/** Disparado quando a API responde 401 com um token salvo (expirado ou inválido). */
export const UNAUTHORIZED_EVENT = 'studyflow:unauthorized'