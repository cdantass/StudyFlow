import axios, { isAxiosError } from 'axios'
import { clearToken, getToken, UNAUTHORIZED_EVENT } from '../auth/token'
import type {
  ChatMessage,
  Difficulty,
  Flashcard,
  FollowUp,
  Letter,
  Material,
  NewUser,
  QuizAnswer,
  QuizResult,
  QuizSession,
  StudyProfile,
  Subject,
  Summary,
  TopicPerformance,
  User,
} from './types'

// As chamadas de IA (Ollama) podem levar minutos; o backend espera até 300 s.
const http = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? '/api',
  timeout: 330_000,
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (
      isAxiosError(error) &&
      error.response?.status === 401 &&
      getToken() // 401 do próprio login (credenciais erradas) não derruba a sessão
    ) {
      clearToken()
      window.dispatchEvent(new Event(UNAUTHORIZED_EVENT))
    }
    return Promise.reject(error)
  },
)

const get = <T>(url: string) => http.get<T>(url).then((r) => r.data)
const post = <T>(url: string, body?: unknown) =>
  http.post<T>(url, body).then((r) => r.data)

/** Extrai a mensagem do ErrorResponse do backend ({ timestamp, status, error, message }). */
export function errorMessage(error: unknown): string {
  if (isAxiosError(error)) {
    const data = error.response?.data as { message?: string } | undefined
    if (data?.message) return data.message
    if (error.code === 'ECONNABORTED')
      return 'A IA demorou demais para responder. Tente novamente.'
    if (!error.response)
      return 'Não foi possível falar com o servidor. O backend está rodando em localhost:8080?'
  }
  return 'Algo deu errado. Tente novamente.'
}

export const api = {
  auth: {
    login: (email: string, password: string) =>
      post<{ token: string }>('/auth/login', { email, password }).then((r) => r.token),
  },
  users: {
    create: (body: NewUser) => post<User>('/users', body),
    me: () => get<User>('/users/me'),
  },
  subjects: {
    list: () => get<Subject[]>('/subjects'),
    get: (id: number) => get<Subject>(`/subjects/${id}`),
    create: (title: string) => post<Subject>('/subjects', { title }),
    rename: (id: number, title: string) =>
      http.put<Subject>(`/subjects/${id}`, { title }).then((r) => r.data),
    remove: (id: number) => http.delete(`/subjects/${id}`).then(() => undefined),
  },
  materials: {
    list: (subjectId: number) => get<Material[]>(`/subjects/${subjectId}/materials`),
    upload: (subjectId: number, file: File) => {
      const form = new FormData()
      form.append('file', file)
      return post<Material>(`/subjects/${subjectId}/materials`, form)
    },
    remove: (subjectId: number, id: number) =>
      http.delete(`/subjects/${subjectId}/materials/${id}`).then(() => undefined),
    summaries: (materialId: number) =>
      get<Summary[]>(`/materials/${materialId}/summaries`),
    summarize: (materialId: number) =>
      post<Summary>(`/materials/${materialId}/summaries`),
    ask: (materialId: number, question: string) =>
      post<{ answer: string }>(`/materials/${materialId}/ask`, {
        question,
      }).then((r) => r.answer),
  },
  chat: {
    createSession: (subjectId: number) =>
      post<{ sessionId: number; subjectId: number }>('/chat/sessions', {
        subjectId,
      }),
    send: (sessionId: number, message: string) =>
      post<ChatMessage>(`/chat/${sessionId}/messages`, { message }),
    messages: (sessionId: number) =>
      get<ChatMessage[]>(`/chat/sessions/${sessionId}/messages`),
  },
  quiz: {
    generate: (
      subjectId: number,
      body: { quantity: number; difficulty: Difficulty },
    ) => post<QuizSession>(`/subjects/${subjectId}/adaptive-quiz`, body),
    answer: (questionId: number, answer: Letter) =>
      post<QuizAnswer>(`/quiz/questions/${questionId}/answer`, { answer }),
    result: (sessionId: number) =>
      get<QuizResult>(`/quiz/sessions/${sessionId}/result`),
    followUp: (questionId: number) =>
      post<FollowUp>(`/quiz/follow-up/${questionId}`),
  },
  flashcards: {
    list: (subjectId: number) =>
      get<Flashcard[]>(`/subjects/${subjectId}/flashcards`),
    generate: (subjectId: number, quantity: number) =>
      post<Flashcard[]>(`/subjects/${subjectId}/flashcards`, { quantity }),
  },
  analytics: {
    topics: (subjectId: number) =>
      get<TopicPerformance[]>(`/subjects/${subjectId}/analytics`),
    profile: (userId: number, subjectId: number) =>
      get<StudyProfile>(`/users/${userId}/study-profile/${subjectId}`),
  },
}