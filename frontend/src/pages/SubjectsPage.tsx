import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import type { Subject } from '../api/types'
import { Button, Empty, ErrorNote, Spinner } from '../components/ui'
import { useAction } from '../hooks/useAction'
import { useQuery } from '../hooks/useQuery'
import { inputClass } from '../lib/styles'

export default function SubjectsPage() {
  const subjects = useQuery(() => api.subjects.list(), 'subjects')
  const action = useAction()
  const [title, setTitle] = useState('')
  const [editing, setEditing] = useState<number | null>(null)
  const [draft, setDraft] = useState('')

  async function add(e: FormEvent) {
    e.preventDefault()
    const value = title.trim()
    if (!value) return
    const created = await action.run(() => api.subjects.create(value))
    if (created) {
      setTitle('')
      subjects.reload()
    }
  }

  async function rename(e: FormEvent, subject: Subject) {
    e.preventDefault()
    const value = draft.trim()
    if (!value) return
    const updated = await action.run(() => api.subjects.rename(subject.id, value))
    if (updated) {
      setEditing(null)
      subjects.reload()
    }
  }

  async function remove(subject: Subject) {
    const ok = window.confirm(
      `Excluir "${subject.title}"? Materiais, quizzes e flashcards dessa disciplina também serão apagados.`,
    )
    if (!ok) return
    await action.run(async () => {
      await api.subjects.remove(subject.id)
      subjects.reload()
    })
  }

  const list = subjects.data ?? []

  return (
    <div>
      <h1 className="text-2xl font-bold tracking-tight">Suas disciplinas</h1>

      <form onSubmit={add} className="mt-5 flex gap-2">
        <input
          className={inputClass}
          placeholder="Nome da disciplina, por exemplo Banco de Dados"
          aria-label="Nome da nova disciplina"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
        />
        <Button type="submit" busy={action.busy} disabled={!title.trim()} className="shrink-0">
          Criar disciplina
        </Button>
      </form>

      <div className="mt-3">
        <ErrorNote>{action.error ?? subjects.error}</ErrorNote>
      </div>

      <div className="mt-6">
        {subjects.loading ? (
          <Spinner label="Carregando disciplinas" />
        ) : list.length === 0 ? (
          <Empty>Crie sua primeira disciplina para enviar PDFs e começar a estudar.</Empty>
        ) : (
          <ul className="border-t border-rule">
            {list.map((s) => (
              <li key={s.id} className="flex items-center gap-2 border-b border-rule py-3">
                {editing === s.id ? (
                  <form onSubmit={(e) => rename(e, s)} className="flex flex-1 gap-2">
                    <input
                      className={inputClass}
                      aria-label="Novo nome da disciplina"
                      value={draft}
                      onChange={(e) => setDraft(e.target.value)}
                      autoFocus
                    />
                    <Button type="submit" busy={action.busy}>
                      Salvar
                    </Button>
                    <Button variant="ghost" onClick={() => setEditing(null)}>
                      Cancelar
                    </Button>
                  </form>
                ) : (
                  <>
                    <Link to={`/disciplinas/${s.id}`} className="flex-1 text-lg font-semibold hover:underline">
                      {s.title}
                    </Link>
                    <Button
                      variant="ghost"
                      onClick={() => {
                        setEditing(s.id)
                        setDraft(s.title)
                      }}
                    >
                      Renomear
                    </Button>
                    <Button variant="danger" onClick={() => remove(s)}>
                      Excluir
                    </Button>
                  </>
                )}
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  )
}