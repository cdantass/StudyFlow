import { useState } from 'react'
import { api } from '../../api/client'
import { Button, Empty, ErrorNote, Prose, Spinner } from '../../components/ui'
import { useAction } from '../../hooks/useAction'
import { useQuery } from '../../hooks/useQuery'
import { inputClass } from '../../lib/styles'

export default function FlashcardsTab({ subjectId }: { subjectId: number }) {
  const cards = useQuery(() => api.flashcards.list(subjectId), subjectId)
  const generate = useAction()
  const [quantity, setQuantity] = useState(10)
  const [index, setIndex] = useState(0)
  const [flipped, setFlipped] = useState(false)

  async function more() {
    const created = await generate.run(() => api.flashcards.generate(subjectId, quantity))
    if (created) cards.reload()
  }

  function go(to: number, total: number) {
    setIndex((to + total) % total)
    setFlipped(false)
  }

  const list = cards.data ?? []
  const current = list[Math.min(index, list.length - 1)]

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-end gap-3">
        <label className="flex w-32 flex-col gap-1 text-sm font-medium">
          Quantidade (1 a 30)
          <input
            className={inputClass}
            type="number"
            min={1}
            max={30}
            value={quantity}
            onChange={(e) => setQuantity(Math.min(30, Math.max(1, Number(e.target.value) || 1)))}
          />
        </label>
        <Button busy={generate.busy} onClick={more}>
          {list.length === 0 ? 'Gerar flashcards' : 'Gerar mais flashcards'}
        </Button>
        {generate.busy && <Spinner label="A IA está criando os cartões…" />}
      </div>

      <ErrorNote>{generate.error ?? cards.error}</ErrorNote>

      {cards.loading ? (
        <Spinner label="Carregando flashcards" />
      ) : !current ? (
        <Empty>Nenhum flashcard ainda. Gere cartões a partir dos PDFs desta disciplina.</Empty>
      ) : (
        <div className="flex flex-col gap-4">
          <p className="text-sm text-ink-soft">
            Cartão {Math.min(index, list.length - 1) + 1} de {list.length}
          </p>
          <button
            type="button"
            onClick={() => setFlipped((f) => !f)}
            aria-label={flipped ? 'Mostrar a pergunta' : 'Mostrar a resposta'}
            className="min-h-48 rounded-md border border-rule bg-sheet p-6 text-left hover:border-ink-soft"
          >
            <span className="mb-3 block text-sm font-semibold text-ink-soft">{flipped ? 'Resposta' : 'Pergunta'}</span>
            <Prose className="text-2xl leading-snug">{flipped ? current.answer : current.question}</Prose>
          </button>
          <div className="flex gap-2">
            <Button variant="ghost" onClick={() => go(index - 1, list.length)} className="border border-rule">
              Anterior
            </Button>
            <Button onClick={() => setFlipped((f) => !f)}>{flipped ? 'Ver pergunta' : 'Ver resposta'}</Button>
            <Button variant="ghost" onClick={() => go(index + 1, list.length)} className="border border-rule">
              Próximo
            </Button>
          </div>
        </div>
      )}
    </div>
  )
}