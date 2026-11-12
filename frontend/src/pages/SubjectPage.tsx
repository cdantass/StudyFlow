import { Link, useParams, useSearchParams } from 'react-router-dom'
import { api } from '../api/client'
import { useUser } from '../auth/useAuth'
import { ErrorNote, Spinner } from '../components/ui'
import { useQuery } from '../hooks/useQuery'
import { cx } from '../lib/cx'
import ChatTab from './tabs/ChatTab'
import FlashcardsTab from './tabs/FlashcardsTab'
import MaterialsTab from './tabs/MaterialsTab'
import PerformanceTab from './tabs/PerformanceTab'
import QuizTab from './tabs/QuizTab'

const TABS = [
  { id: 'materiais', label: 'Materiais' },
  { id: 'chat', label: 'Chat' },
  { id: 'quiz', label: 'Quiz' },
  { id: 'flashcards', label: 'Flashcards' },
  { id: 'desempenho', label: 'Desempenho' },
] as const

type TabId = (typeof TABS)[number]['id']

function isTab(value: string | null): value is TabId {
  return TABS.some((t) => t.id === value)
}

export default function SubjectPage() {
  const userId = useUser().id
  const subjectId = Number(useParams().subjectId)
  const [params, setParams] = useSearchParams()
  const aba = params.get('aba')
  const tab: TabId = isTab(aba) ? aba : 'materiais'

  const subject = useQuery(() => api.subjects.get(subjectId), subjectId)

  if (subject.loading) return <Spinner label="Carregando disciplina" />
  if (!subject.data)
    return (
      <div className="flex flex-col gap-3">
        <ErrorNote>{subject.error ?? 'Disciplina não encontrada.'}</ErrorNote>
        <Link to="/" className="font-semibold underline">
          Voltar para as disciplinas
        </Link>
      </div>
    )

  return (
    <div>
      <Link to="/" className="text-sm text-ink-soft hover:underline">
        Disciplinas
      </Link>
      <h1 className="mt-1 text-2xl font-bold tracking-tight">{subject.data.title}</h1>

      <div role="tablist" aria-label="Seções da disciplina" className="mt-6 flex flex-wrap gap-x-6 gap-y-2 border-b border-rule">
        {TABS.map((t) => (
          <button
            key={t.id}
            id={`tab-${t.id}`}
            role="tab"
            type="button"
            aria-selected={tab === t.id}
            aria-controls={`panel-${t.id}`}
            onClick={() => setParams({ aba: t.id }, { replace: true })}
            className={cx(
              'pb-2 text-sm font-semibold',
              tab === t.id ? 'hl text-ink' : 'text-ink-soft hover:text-ink',
            )}
          >
            {t.label}
          </button>
        ))}
      </div>

      <div className="pt-6">
        {tab === 'materiais' && (
          <section id="panel-materiais" role="tabpanel" aria-labelledby="tab-materiais">
            <MaterialsTab subjectId={subjectId} />
          </section>
        )}

        {/* Chat e Quiz ficam montados (só escondidos) para não perder a conversa nem o quiz em andamento. */}
        <section id="panel-chat" role="tabpanel" aria-labelledby="tab-chat" hidden={tab !== 'chat'}>
          <ChatTab subjectId={subjectId} />
        </section>
        <section id="panel-quiz" role="tabpanel" aria-labelledby="tab-quiz" hidden={tab !== 'quiz'}>
          <QuizTab subjectId={subjectId} />
        </section>

        {tab === 'flashcards' && (
          <section id="panel-flashcards" role="tabpanel" aria-labelledby="tab-flashcards">
            <FlashcardsTab subjectId={subjectId} />
          </section>
        )}
        {tab === 'desempenho' && (
          <section id="panel-desempenho" role="tabpanel" aria-labelledby="tab-desempenho">
            <PerformanceTab userId={userId} subjectId={subjectId} />
          </section>
        )}
      </div>
    </div>
  )
}