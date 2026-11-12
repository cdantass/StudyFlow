import { useEffect, useRef, useState } from 'react'
import type { FormEvent, KeyboardEvent } from 'react'
import { api } from '../../api/client'
import { Button, ErrorNote, Spinner } from '../../components/ui'
import { useAction } from '../../hooks/useAction'
import { cx } from '../../lib/cx'
import { inputClass } from '../../lib/styles'

interface Line {
  id: string
  role: 'USER' | 'ASSISTANT'
  content: string
}

// O histórico vem do servidor; no navegador fica só o id da sessão da disciplina.
const storageKey = (subjectId: number) => `studyflow.chat.session.${subjectId}`

function loadSessionId(subjectId: number): number | null {
  try {
    const raw = localStorage.getItem(storageKey(subjectId))
    const id = raw ? Number(raw) : NaN
    return Number.isInteger(id) && id > 0 ? id : null
  } catch {
    return null
  }
}

function saveSessionId(subjectId: number, sessionId: number | null) {
  try {
    if (sessionId === null) localStorage.removeItem(storageKey(subjectId))
    else localStorage.setItem(storageKey(subjectId), String(sessionId))
  } catch {
    /* armazenamento indisponível: a conversa só não será retomada depois */
  }
}

export default function ChatTab({ subjectId }: { subjectId: number }) {
  const [sessionId, setSessionId] = useState<number | null>(() => loadSessionId(subjectId))
  const [lines, setLines] = useState<Line[]>([])
  const [loadingHistory, setLoadingHistory] = useState<boolean>(() => loadSessionId(subjectId) !== null)
  const [text, setText] = useState('')
  const action = useAction()
  const endRef = useRef<HTMLDivElement>(null)

  // Retoma a conversa salva no servidor.
  useEffect(() => {
    const saved = loadSessionId(subjectId)
    if (saved === null) return
    let alive = true
    api.chat
      .messages(saved)
      .then((messages) => {
        if (!alive) return
        setLines(
          messages.map((m) => ({
            id: `m-${m.id}`,
            role: m.role === 'USER' ? 'USER' : 'ASSISTANT',
            content: m.content,
          })),
        )
      })
      .catch(() => {
        // Sessão que não existe mais ou não é desta conta: começa uma conversa nova.
        if (!alive) return
        saveSessionId(subjectId, null)
        setSessionId(null)
      })
      .finally(() => {
        if (alive) setLoadingHistory(false)
      })
    return () => {
      alive = false
    }
  }, [subjectId])

  useEffect(() => {
    endRef.current?.scrollIntoView({ block: 'end' })
  }, [lines.length, action.busy])

  async function send(e?: FormEvent) {
    e?.preventDefault()
    const message = text.trim()
    if (!message || action.busy) return

    const mine: Line = { id: `u-${Date.now()}`, role: 'USER', content: message }
    setText('')
    setLines((l) => [...l, mine])

    await action.run(async () => {
      let id = sessionId
      if (id === null) {
        id = (await api.chat.createSession(subjectId)).sessionId
        setSessionId(id)
        saveSessionId(subjectId, id)
      }
      const reply = await api.chat.send(id, message)
      const line: Line = { id: `a-${reply.id}`, role: 'ASSISTANT', content: reply.content }
      setLines((l) => [...l, line])
    })
  }

  function newConversation() {
    saveSessionId(subjectId, null)
    setSessionId(null)
    setLines([])
  }

  function onKeyDown(e: KeyboardEvent<HTMLTextAreaElement>) {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      void send()
    }
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex items-center justify-between gap-3">
        <p className="text-sm text-ink-soft">
          As respostas usam todos os PDFs desta disciplina como base.
        </p>
        {lines.length > 0 && (
          <Button variant="ghost" disabled={action.busy} onClick={newConversation}>
            Nova conversa
          </Button>
        )}
      </div>

      <div
        className="flex max-h-[28rem] min-h-40 flex-col gap-4 overflow-y-auto rounded-md border border-rule bg-sheet p-4"
        aria-live="polite"
      >
        {loadingHistory && <Spinner label="Carregando a conversa" />}
        {!loadingHistory && lines.length === 0 && (
          <p className="text-ink-soft">Pergunte algo sobre o conteúdo que você enviou.</p>
        )}
        {lines.map((l) => (
          <div key={l.id} className={cx('flex flex-col', l.role === 'USER' ? 'items-end' : 'items-start')}>
            <span className="mb-1 text-xs text-ink-soft">{l.role === 'USER' ? 'Você' : 'Tutor'}</span>
            <div
              className={cx(
                'max-w-[85%] whitespace-pre-wrap rounded-md px-3 py-2',
                l.role === 'USER'
                  ? 'bg-ink text-sheet'
                  : 'border border-rule bg-paper font-read text-lg leading-relaxed',
              )}
            >
              {l.content}
            </div>
          </div>
        ))}
        {action.busy && <Spinner label="O tutor está pensando…" />}
        <div ref={endRef} />
      </div>

      <ErrorNote>{action.error}</ErrorNote>

      <form onSubmit={send} className="flex gap-2">
        <textarea
          className={inputClass}
          rows={2}
          maxLength={4000}
          placeholder="Escreva sua pergunta. Enter envia, Shift+Enter quebra a linha."
          aria-label="Mensagem para o tutor"
          value={text}
          onChange={(e) => setText(e.target.value)}
          onKeyDown={onKeyDown}
        />
        <Button type="submit" disabled={!text.trim() || action.busy} className="shrink-0 self-end">
          Enviar
        </Button>
      </form>
    </div>
  )
}