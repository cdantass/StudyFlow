import type { ButtonHTMLAttributes, ReactNode } from 'react'
import { cx } from '../lib/cx'

export function Spinner({ label }: { label?: string }) {
  return (
    <span role="status" className="inline-flex items-center gap-2 text-ink-soft">
      <span
        aria-hidden="true"
        className="h-4 w-4 animate-spin rounded-full border-2 border-rule border-t-ink motion-reduce:animate-none"
      />
      {label}
    </span>
  )
}

type Variant = 'primary' | 'ghost' | 'danger'

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant
  busy?: boolean
}

const variants: Record<Variant, string> = {
  primary: 'bg-ink text-sheet hover:bg-ink/90',
  ghost: 'text-ink hover:bg-ink/10',
  danger: 'text-bad hover:bg-bad/10',
}

export function Button({
  variant = 'primary',
  busy,
  className,
  children,
  disabled,
  type = 'button',
  ...rest
}: ButtonProps) {
  return (
    <button
      type={type}
      disabled={disabled || busy}
      className={cx(
        'inline-flex items-center justify-center gap-2 rounded-md px-3 py-2 text-sm font-semibold transition-colors disabled:cursor-not-allowed disabled:opacity-50',
        variants[variant],
        className,
      )}
      {...rest}
    >
      {busy && (
        <span
          aria-hidden="true"
          className="h-3.5 w-3.5 animate-spin rounded-full border-2 border-current border-t-transparent motion-reduce:animate-none"
        />
      )}
      {children}
    </button>
  )
}

export function ErrorNote({ children }: { children: ReactNode }) {
  if (!children) return null
  return (
    <p role="alert" className="rounded-md border border-bad/40 bg-bad/5 px-3 py-2 text-sm text-bad">
      {children}
    </p>
  )
}

export function Empty({ children }: { children: ReactNode }) {
  return <p className="py-6 text-ink-soft">{children}</p>
}

/** Texto de leitura (respostas da IA, resumos, cartões): serifa e quebras de linha preservadas. */
export function Prose({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <div className={cx('max-w-prose whitespace-pre-wrap font-read text-lg leading-relaxed', className)}>
      {children}
    </div>
  )
}