import { api } from '../../api/client'
import { Empty, ErrorNote, Spinner } from '../../components/ui'
import { useQuery } from '../../hooks/useQuery'

const WEAK_BELOW = 60 // mesmo limite usado pelo backend em /analytics/weaknesses
const STRONG_FROM = 80 // e em /analytics/strengths

export default function PerformanceTab({ userId, subjectId }: { userId: number; subjectId: number }) {
  const topics = useQuery(() => api.analytics.topics(subjectId), subjectId)
  const profile = useQuery(() => api.analytics.profile(userId, subjectId), subjectId)

  if (topics.loading || profile.loading) return <Spinner label="Calculando desempenho" />

  const error = topics.error ?? profile.error
  const list = topics.data ?? []
  const p = profile.data

  if (error) return <ErrorNote>{error}</ErrorNote>
  if (!p || list.length === 0)
    return <Empty>Responda um quiz para ver seu desempenho por tópico.</Empty>

  return (
    <div className="flex flex-col gap-8">
      <div>
        <p className="text-4xl font-bold tracking-tight">{Math.round(p.overallAccuracy)}%</p>
        <p className="mt-1 text-ink-soft">
          {p.totalCorrectAnswers} acertos em {p.totalQuestions} questões respondidas
        </p>
        {list.length > 1 && (
          <p className="mt-3">
            Melhor tópico: <strong>{p.strongestTopic ?? '—'}</strong>. Precisa de mais atenção:{' '}
            <strong>{p.weakestTopic ?? '—'}</strong>.
          </p>
        )}
      </div>

      <ul className="border-t border-rule">
        {list.map((t) => {
          const status =
            t.accuracy < WEAK_BELOW ? 'Revisar' : t.accuracy >= STRONG_FROM ? 'Dominado' : 'Em progresso'
          return (
            <li key={t.topic} className="border-b border-rule py-3">
              <div className="flex items-baseline justify-between gap-3">
                <span className="font-semibold">{t.topic}</span>
                <span className="text-sm text-ink-soft">
                  {t.correctAnswers}/{t.totalQuestions} · {Math.round(t.accuracy)}% · {status}
                </span>
              </div>
              <div
                role="progressbar"
                aria-label={`Acertos em ${t.topic}`}
                aria-valuemin={0}
                aria-valuemax={100}
                aria-valuenow={Math.round(t.accuracy)}
                className="mt-2 h-2 rounded-full bg-rule"
              >
                <div
                  className={t.accuracy < WEAK_BELOW ? 'h-2 rounded-full bg-bad' : 'h-2 rounded-full bg-ok'}
                  style={{ width: `${t.accuracy}%` }}
                />
              </div>
            </li>
          )
        })}
      </ul>
    </div>
  )
}