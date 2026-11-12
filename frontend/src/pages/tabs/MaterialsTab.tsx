import { useState } from 'react'
import type { ChangeEvent, FormEvent } from 'react'
import { api } from '../../api/client'
import type { Material } from '../../api/types'
import { Button, Empty, ErrorNote, Prose, Spinner } from '../../components/ui'
import { useAction } from '../../hooks/useAction'
import { useQuery } from '../../hooks/useQuery'
import { inputClass } from '../../lib/styles'

interface Props {
  subjectId: number
}

export default function MaterialsTab({ subjectId }: Props) {
  const materials = useQuery(() => api.materials.list(subjectId), subjectId)
  const upload = useAction()
  const [warning, setWarning] = useState<string | null>(null)

  async function onFile(e: ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file) return
    setWarning(null)
    if (!file.name.toLowerCase().endsWith('.pdf')) {
      setWarning('Por enquanto só PDFs são aceitos.')
      return
    }
    const created = await upload.run(() => api.materials.upload(subjectId, file))
    if (created) materials.reload()
  }

  const list = materials.data ?? []

  return (
    <div className="flex flex-col gap-5">
      <div>
        <label className="inline-flex cursor-pointer items-center rounded-md bg-ink px-3 py-2 text-sm font-semibold text-sheet has-[:disabled]:cursor-not-allowed has-[:disabled]:opacity-50 has-[:focus-visible]:outline-3 has-[:focus-visible]:outline-offset-2">
          Enviar PDF
          <input type="file" accept="application/pdf,.pdf" className="sr-only" onChange={onFile} disabled={upload.busy} />
        </label>
        <p className="mt-2 text-sm text-ink-soft">
          O PDF é lido e indexado para o chat e os quizzes. Arquivos grandes podem levar alguns minutos.
          PDFs escaneados (só imagem) ainda não funcionam.
        </p>
        {upload.busy && (
          <div className="mt-3">
            <Spinner label="Lendo e indexando o PDF…" />
          </div>
        )}
      </div>

      <ErrorNote>{warning ?? upload.error ?? materials.error}</ErrorNote>

      {materials.loading ? (
        <Spinner label="Carregando materiais" />
      ) : list.length === 0 ? (
        <Empty>Nenhum material ainda. Envie um PDF para gerar resumos e tirar dúvidas.</Empty>
      ) : (
        <ul className="border-t border-rule">
          {list.map((m) => (
            <MaterialRow key={m.id} subjectId={subjectId} material={m} onDeleted={materials.reload} />
          ))}
        </ul>
      )}
    </div>
  )
}

function MaterialRow({
  subjectId,
  material,
  onDeleted,
}: Props & { material: Material; onDeleted: () => void }) {
  const [open, setOpen] = useState(false)
  const remove = useAction()

  async function onRemove() {
    if (!window.confirm(`Excluir "${material.fileName}"?`)) return
    const done = await remove.run(async () => {
      await api.materials.remove(subjectId, material.id)
      return true
    })
    if (done) onDeleted()
  }

  return (
    <li className="border-b border-rule py-3">
      <div className="flex flex-wrap items-center gap-2">
        <div className="min-w-0 flex-1">
          <p className="truncate font-semibold">{material.fileName}</p>
          <p className="text-sm text-ink-soft">
            Enviado em {new Date(material.uploadDate).toLocaleDateString('pt-BR')}
          </p>
        </div>
        <Button variant="ghost" aria-expanded={open} onClick={() => setOpen((v) => !v)}>
          {open ? 'Fechar' : 'Resumir e perguntar'}
        </Button>
        <Button variant="danger" busy={remove.busy} onClick={onRemove}>
          Excluir
        </Button>
      </div>
      {remove.error && <ErrorNote>{remove.error}</ErrorNote>}
      {open && <MaterialPanel materialId={material.id} />}
    </li>
  )
}

function MaterialPanel({ materialId }: { materialId: number }) {
  const summaries = useQuery(() => api.materials.summaries(materialId), materialId)
  const generate = useAction()
  const ask = useAction()
  const [question, setQuestion] = useState('')
  const [answer, setAnswer] = useState<string | null>(null)

  async function summarize() {
    const created = await generate.run(() => api.materials.summarize(materialId))
    if (created) summaries.reload()
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    const q = question.trim()
    if (!q) return
    const result = await ask.run(() => api.materials.ask(materialId, q))
    if (result !== undefined) setAnswer(result)
  }

  const list = [...(summaries.data ?? [])].reverse()

  return (
    <div className="mt-4 grid gap-8 rounded-md border border-rule bg-sheet p-4 md:grid-cols-2">
      <div className="flex flex-col gap-3">
        <h3 className="font-semibold">Resumos</h3>
        <div>
          <Button variant="ghost" busy={generate.busy} onClick={summarize} className="border border-rule">
            Gerar resumo
          </Button>
        </div>
        {generate.busy && <Spinner label="A IA está resumindo. Pode levar um minuto…" />}
        <ErrorNote>{generate.error ?? summaries.error}</ErrorNote>
        {summaries.loading ? (
          <Spinner />
        ) : list.length === 0 ? (
          <p className="text-sm text-ink-soft">Ainda não há resumos deste material.</p>
        ) : (
          list.map((s) => (
            <article key={s.id} className="border-t border-rule pt-3">
              <p className="mb-1 text-xs text-ink-soft">{new Date(s.createdAt).toLocaleString('pt-BR')}</p>
              <Prose className="text-base">{s.content}</Prose>
            </article>
          ))
        )}
      </div>

      <div className="flex flex-col gap-3">
        <h3 className="font-semibold">Pergunte ao material</h3>
        <form onSubmit={submit} className="flex flex-col gap-2">
          <textarea
            className={inputClass}
            rows={3}
            maxLength={2000}
            placeholder="O que você quer entender deste PDF?"
            aria-label="Sua pergunta sobre o material"
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
          />
          <div>
            <Button type="submit" busy={ask.busy} disabled={!question.trim()}>
              Perguntar
            </Button>
          </div>
        </form>
        {ask.busy && <Spinner label="Procurando nos trechos do PDF…" />}
        <ErrorNote>{ask.error}</ErrorNote>
        {answer && <Prose className="border-t border-rule pt-3 text-base">{answer}</Prose>}
      </div>
    </div>
  )
}