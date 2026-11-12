import { useState } from 'react'
import { api } from '../../api/client'
import type { Difficulty, FollowUp, Letter, QuizAnswer, QuizResult, QuizSession } from '../../api/types'
import { Button, ErrorNote, Prose, Spinner } from '../../components/ui'
import { useAction } from '../../hooks/useAction'
import { cx } from '../../lib/cx'
import { inputClass } from '../../lib/styles'

const LETTERS: Letter[] = ['A', 'B', 'C', 'D']

const DIFFICULTIES: { id: Difficulty; label: string }[] = [
  { id: 'EASY', label: 'Fácil' },
  { id: 'MEDIUM', label: 'Médio' },
  { id: 'HARD', label: 'Difícil' },
]

type Phase = 'setup' | 'running' | 'done'

export default function QuizTab({ subjectId }: { subjectId: number }) {
  const [phase, setPhase] = useState<Phase>('setup')
  const [quantity, setQuantity] = useState(5)
  const [difficulty, setDifficulty] = useState<Difficulty>('MEDIUM')
  const [session, setSession] = useState<QuizSession | null>(null)
  const [index, setIndex] = useState(0)
  const [picked, setPicked] = useState<Letter | null>(null)
  const [feedback, setFeedback] = useState<QuizAnswer | null>(null)
  const [result, setResult] = useState<QuizResult | null>(null)

  const generate = useAction()
  const answer = useAction()
  const finish = useAction()

  async function start() {
    const created = await generate.run(() => api.quiz.generate(subjectId, { quantity, difficulty }))
    if (!created) return
    setSession(created)
    setIndex(0)
    setPicked(null)
    setFeedback(null)
    setResult(null)
    setPhase('running')
  }

  async function submit(question: { id: number }) {
    if (!picked) return
    const res = await answer.run(() => api.quiz.answer(question.id, picked))
    if (res) setFeedback(res)
  }

  async function next() {
    if (!session) return
    if (index + 1 < session.questions.length) {
      setIndex(index + 1)
      setPicked(null)
      setFeedback(null)
      return
    }
    const res = await finish.run(() => api.quiz.result(session.sessionId))
    if (res) {
      setResult(res)
      setPhase('done')
    }
  }

  if (phase === 'setup')
    return (
      <div className="flex max-w-md flex-col gap-5">
        <p className="text-ink-soft">
          As questões são geradas a partir dos PDFs da disciplina e dão mais peso aos tópicos em que você
          mais errou.
        </p>
        <fieldset>
          <legend className="mb-2 text-sm font-medium">Dificuldade</legend>
          <div className="flex gap-5">
            {DIFFICULTIES.map((d) => (
              <label
                key={d.id}
                className={cx('cursor-pointer pb-1 text-sm font-semibold has-[:focus-visible]:outline-3 has-[:focus-visible]:outline-offset-2', difficulty === d.id ? 'hl' : 'text-ink-soft')}
              >
                <input
                  type="radio"
                  name="difficulty"
                  className="sr-only"
                  checked={difficulty === d.id}
                  onChange={() => setDifficulty(d.id)}
                />
                {d.label}
              </label>
            ))}
          </div>
        </fieldset>
        <label className="flex w-32 flex-col gap-1 text-sm font-medium">
          Questões (1 a 20)
          <input
            className={inputClass}
            type="number"
            min={1}
            max={20}
            value={quantity}
            onChange={(e) => setQuantity(Math.min(20, Math.max(1, Number(e.target.value) || 1)))}
          />
        </label>
        <ErrorNote>{generate.error}</ErrorNote>
        <div>
          <Button busy={generate.busy} onClick={start}>
            Gerar quiz
          </Button>
        </div>
        {generate.busy && <Spinner label="A IA está criando as questões. Pode levar alguns minutos…" />}
      </div>
    )

  if (phase === 'done' && result)
    return (
      <div className="flex max-w-md flex-col gap-4">
        <p className="text-4xl font-bold tracking-tight">{Math.round(result.percentage)}%</p>
        <p className="text-lg">
          Você acertou {result.correct} de {result.total} questões.
        </p>
        <p className="text-ink-soft">Veja o detalhe por tópico na aba Desempenho.</p>
        <div>
          <Button
            onClick={() => {
              setPhase('setup')
              setSession(null)
            }}
          >
            Fazer outro quiz
          </Button>
        </div>
      </div>
    )

  const question = session?.questions[index]
  if (!session || !question) return null

  const options: Record<Letter, string> = {
    A: question.optionA,
    B: question.optionB,
    C: question.optionC,
    D: question.optionD,
  }
  const isLast = index + 1 === session.questions.length

  return (
    <div className="flex flex-col gap-5">
      <p className="text-sm text-ink-soft">
        Questão {index + 1} de {session.questions.length}
      </p>
      <Prose className="max-w-none text-xl">{question.question}</Prose>

      <OptionList
        options={options}
        picked={picked}
        correct={feedback ? feedback.correctAnswer : null}
        disabled={feedback !== null || answer.busy}
        onPick={setPicked}
      />

      <ErrorNote>{answer.error ?? finish.error}</ErrorNote>

      {!feedback ? (
        <div>
          <Button busy={answer.busy} disabled={!picked} onClick={() => submit(question)}>
            Responder
          </Button>
          {answer.busy && (
            <span className="ml-3">
              <Spinner label="Corrigindo. Se você errou, a IA prepara uma explicação…" />
            </span>
          )}
        </div>
      ) : (
        <div className="flex flex-col gap-4">
          <p className={cx('font-semibold', feedback.correct ? 'text-ok' : 'text-bad')}>
            {feedback.correct ? 'Resposta correta.' : `Resposta incorreta. A correta é a alternativa ${feedback.correctAnswer}.`}
          </p>
          {feedback.explanation && (
            <Prose className="border-l-2 border-mark pl-4 text-base">{feedback.explanation}</Prose>
          )}
          {!feedback.correct && <FollowUpQuestion questionId={question.id} />}
          <div>
            <Button busy={finish.busy} onClick={next}>
              {isLast ? 'Ver resultado' : 'Próxima questão'}
            </Button>
          </div>
        </div>
      )}
    </div>
  )
}

function OptionList({
  options,
  picked,
  correct,
  disabled,
  onPick,
}: {
  options: Record<Letter, string>
  picked: Letter | null
  correct: Letter | null
  disabled: boolean
  onPick: (letter: Letter) => void
}) {
  return (
    <div role="radiogroup" className="flex flex-col gap-2">
      {LETTERS.map((letter) => {
        const isCorrect = correct === letter
        const isWrongPick = correct !== null && picked === letter && !isCorrect
        return (
          <button
            key={letter}
            type="button"
            role="radio"
            aria-checked={picked === letter}
            disabled={disabled}
            onClick={() => onPick(letter)}
            className={cx(
              'flex gap-3 rounded-md border px-3 py-2 text-left disabled:cursor-default',
              isCorrect && 'border-ok bg-ok/10',
              isWrongPick && 'border-bad bg-bad/10',
              !isCorrect && !isWrongPick && picked === letter && 'border-ink bg-sheet',
              !isCorrect && !isWrongPick && picked !== letter && 'border-rule bg-sheet hover:border-ink-soft',
            )}
          >
            <span className={cx('font-bold', picked === letter && correct === null && 'hl')}>{letter}</span>
            <span className="flex-1">{options[letter]}</span>
            {isCorrect && <span className="text-sm font-semibold text-ok">Correta</span>}
            {isWrongPick && <span className="text-sm font-semibold text-bad">Sua resposta</span>}
          </button>
        )
      })}
    </div>
  )
}

/**
 * A questão "parecida" gerada pela API não é salva no banco (não tem id),
 * então ela é corrigida aqui no navegador, comparando com `correctAnswer`.
 */
function FollowUpQuestion({ questionId }: { questionId: number }) {
  const [item, setItem] = useState<FollowUp | null>(null)
  const [picked, setPicked] = useState<Letter | null>(null)
  const load = useAction()

  async function fetchOne() {
    const res = await load.run(() => api.quiz.followUp(questionId))
    if (res) {
      setItem(res)
      setPicked(null)
    }
  }

  if (!item)
    return (
      <div className="flex flex-col items-start gap-2">
        <Button variant="ghost" busy={load.busy} onClick={fetchOne} className="border border-rule">
          Praticar uma questão parecida
        </Button>
        <ErrorNote>{load.error}</ErrorNote>
      </div>
    )

  return (
    <div className="flex flex-col gap-3 rounded-md border border-rule bg-sheet p-4">
      <p className="text-sm text-ink-soft">
        Questão parecida{item.topic ? ` sobre ${item.topic}` : ''} (não conta no seu desempenho)
      </p>
      <Prose className="max-w-none text-lg">{item.question}</Prose>
      <OptionList
        options={{ A: item.optionA, B: item.optionB, C: item.optionC, D: item.optionD }}
        picked={picked}
        correct={picked ? item.correctAnswer : null}
        disabled={picked !== null}
        onPick={setPicked}
      />
      {picked && (
        <div className="flex items-center gap-3">
          <p className={cx('font-semibold', picked === item.correctAnswer ? 'text-ok' : 'text-bad')}>
            {picked === item.correctAnswer ? 'Acertou.' : `Errou. A correta é a ${item.correctAnswer}.`}
          </p>
          <Button variant="ghost" busy={load.busy} onClick={fetchOne}>
            Outra parecida
          </Button>
        </div>
      )}
    </div>
  )
}