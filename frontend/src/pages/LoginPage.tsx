import { useState } from 'react'
import type { FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { Button, ErrorNote } from '../components/ui'
import { useAction } from '../hooks/useAction'
import { cx } from '../lib/cx'
import { inputClass } from '../lib/styles'

type Mode = 'create' | 'enter'

export default function LoginPage() {
  const { user, login, register } = useAuth()
  const navigate = useNavigate()
  const [mode, setMode] = useState<Mode>('enter')
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const action = useAction()

  if (user) return <Navigate to="/" replace />

  async function submit(e: FormEvent) {
    e.preventDefault()

    const done = await action.run(async () => {
      if (mode === 'create') {
        await register({ name: name.trim(), email: email.trim(), password })
      } else {
        await login(email.trim(), password)
      }
      return true
    })

    if (done) navigate('/')
  }

  return (
    <div className="mx-auto flex min-h-screen max-w-md flex-col justify-center px-4 py-10">
      <h1 className="text-3xl font-bold tracking-tight">StudyFlow</h1>
      <p className="mt-2 text-ink-soft">
        Envie seus PDFs, converse com o conteúdo e treine com quizzes e flashcards.
      </p>

      <div role="tablist" className="mt-8 flex gap-5 border-b border-rule">
        {(
          [
            ['enter', 'Entrar'],
            ['create', 'Criar conta'],
          ] as const
        ).map(([id, label]) => (
          <button
            key={id}
            role="tab"
            type="button"
            aria-selected={mode === id}
            onClick={() => setMode(id)}
            className={cx(
              'pb-2 text-sm font-semibold',
              mode === id ? 'hl text-ink' : 'text-ink-soft hover:text-ink',
            )}
          >
            {label}
          </button>
        ))}
      </div>

      <form onSubmit={submit} className="mt-6 flex flex-col gap-4">
        {mode === 'create' && (
          <label className="flex flex-col gap-1 text-sm font-medium">
            Nome
            <input
              className={inputClass}
              value={name}
              onChange={(e) => setName(e.target.value)}
              required
              autoComplete="name"
            />
          </label>
        )}
        <label className="flex flex-col gap-1 text-sm font-medium">
          E-mail
          <input
            className={inputClass}
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
            autoComplete="email"
          />
        </label>
        <label className="flex flex-col gap-1 text-sm font-medium">
          {mode === 'create' ? 'Senha (mínimo de 6 caracteres)' : 'Senha'}
          <input
            className={inputClass}
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            minLength={mode === 'create' ? 8 : undefined}
            autoComplete={mode === 'create' ? 'new-password' : 'current-password'}
          />
        </label>

        <ErrorNote>{action.error}</ErrorNote>

        <Button type="submit" busy={action.busy}>
          {mode === 'create' ? 'Criar conta e entrar' : 'Entrar'}
        </Button>
      </form>
    </div>
  )
}