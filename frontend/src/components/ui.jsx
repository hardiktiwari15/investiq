import { AlertTriangle, Info, Loader2, X } from 'lucide-react'
import { dateTime, tone } from '../utils/format'

export function Card({ title, action, children, className = '' }) {
  return (
    <section className={`card ${className}`}>
      {(title || action) && (
        <header className="mb-4 flex items-center justify-between gap-3">
          {title && <h2 className="text-sm font-semibold text-slate-200">{title}</h2>}
          {action}
        </header>
      )}
      {children}
    </section>
  )
}

export function StatCard({ label, value, sub, valueClass = '', icon: Icon }) {
  return (
    <div className="card">
      <div className="flex items-start justify-between">
        <p className="text-xs font-medium uppercase tracking-wide text-slate-400">{label}</p>
        {Icon && <span className="grid h-8 w-8 place-items-center rounded-lg bg-accent/15 text-accent"><Icon size={16} aria-hidden /></span>}
      </div>
      <p className={`mt-2 text-xl font-bold tracking-tight sm:text-2xl ${valueClass}`}>{value}</p>
      {sub && <p className="mt-1 text-xs text-slate-400">{sub}</p>}
    </div>
  )
}

export function Spinner({ label = 'Loading…' }) {
  return (
    <div role="status" className="flex items-center justify-center gap-2 py-10 text-sm text-slate-400">
      <Loader2 className="animate-spin" size={18} /> {label}
    </div>
  )
}

export function ErrorBox({ message, onRetry }) {
  if (!message) return null
  return (
    <div role="alert" className="flex items-start gap-3 rounded-lg border border-loss/40 bg-loss/10 p-3 text-sm text-red-200">
      <AlertTriangle size={18} className="mt-0.5 shrink-0" />
      <div className="flex-1">{message}</div>
      {onRetry && (
        <button className="underline" onClick={onRetry}>
          Retry
        </button>
      )}
    </div>
  )
}

export function Notice({ children, kind = 'info' }) {
  const styles = kind === 'warn' ? 'border-amber-500/40 bg-amber-500/10 text-amber-100' : 'border-accent-blue/40 bg-accent-blue/10 text-blue-100'
  return (
    <div className={`flex items-start gap-2 rounded-lg border p-3 text-xs ${styles}`}>
      <Info size={14} className="mt-0.5 shrink-0" />
      <div>{children}</div>
    </div>
  )
}

/** Honest data-freshness label: market data here is delayed, never live. */
export function DataStamp({ asOf, status }) {
  const label = status === 'STALE' ? 'Last stored price' : status === 'UNAVAILABLE' ? 'No price' : 'Delayed'
  return (
    <span className="text-xs text-slate-400" title="Prices come from a delayed public data feed and are not live quotes">
      {label}
      {asOf ? ` · as of ${dateTime(asOf)}` : ''}
    </span>
  )
}

export function Badge({ children, color = 'slate' }) {
  const map = {
    green: 'bg-gain/15 text-gain',
    red: 'bg-loss/15 text-loss',
    amber: 'bg-amber-500/15 text-amber-300',
    violet: 'bg-accent/20 text-violet-300',
    slate: 'bg-navy-600 text-slate-300',
  }
  return <span className={`inline-block rounded-full px-2 py-0.5 text-xs font-medium ${map[color]}`}>{children}</span>
}

export const sentimentColor = (s) => (s === 'Positive' ? 'green' : s === 'Negative' ? 'red' : 'slate')
export const riskColor = (c) => (/low/i.test(c || '') ? 'green' : /high/i.test(c || '') ? 'red' : 'amber')

export function Modal({ title, onClose, children, wide }) {
  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/70 p-0 sm:items-center sm:p-4" role="dialog" aria-modal="true" aria-label={title}>
      <div className={`max-h-[92vh] w-full overflow-y-auto rounded-t-2xl border border-navy-600 bg-navy-800 p-5 sm:rounded-2xl ${wide ? 'sm:max-w-3xl' : 'sm:max-w-lg'}`}>
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-base font-semibold">{title}</h3>
          <button onClick={onClose} aria-label="Close" className="rounded p-1 text-slate-400 hover:bg-navy-700">
            <X size={18} />
          </button>
        </div>
        {children}
      </div>
    </div>
  )
}

export function Field({ label, error, children, htmlFor }) {
  return (
    <div>
      <label className="label" htmlFor={htmlFor}>
        {label}
      </label>
      {children}
      {error && (
        <p className="mt-1 text-xs text-loss" role="alert">
          {error}
        </p>
      )}
    </div>
  )
}

export function Money({ value, children, className = '' }) {
  return <span className={`${tone(value)} ${className}`}>{children}</span>
}

export function Empty({ children }) {
  return <p className="py-8 text-center text-sm text-slate-400">{children}</p>
}

export const chartColors = ['#7c6cff', '#3b82f6', '#22c55e', '#f59e0b', '#ec4899', '#14b8a6', '#a78bfa', '#f97316', '#84cc16', '#06b6d4']
export const chartTooltip = {
  contentStyle: { background: '#111a2e', border: '1px solid #243352', borderRadius: 8, color: '#e2e8f0', fontSize: 12 },
  itemStyle: { color: '#e2e8f0' },
  labelStyle: { color: '#94a3b8' },
}
