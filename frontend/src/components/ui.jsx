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
        <p className="text-sm font-medium text-slate-400">{label}</p>
        {Icon && <Icon size={16} className="text-slate-500" aria-hidden />}
      </div>
      <p className={`mt-1.5 font-display text-2xl font-bold tracking-tight sm:text-[28px] ${valueClass}`}>{value}</p>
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
    <div role="alert" className="flex items-start gap-3 rounded-lg border border-loss/40 bg-loss/10 p-3 text-sm text-[#8C1D1D]">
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
  const styles = kind === 'warn' ? 'border-gold/50 bg-gold/10 text-[#6B4500]' : 'border-accent/25 bg-accent/5 text-slate-300'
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
    amber: 'bg-gold/20 text-[#8A5A00]',
    violet: 'bg-accent/10 text-accent',
    slate: 'bg-navy-900 text-slate-300',
  }
  return <span className={`inline-block rounded-full px-2 py-0.5 text-xs font-medium ${map[color]}`}>{children}</span>
}

export const sentimentColor = (s) => (s === 'Positive' ? 'green' : s === 'Negative' ? 'red' : 'slate')
export const riskColor = (c) => (/low/i.test(c || '') ? 'green' : /high/i.test(c || '') ? 'red' : 'amber')

export function Modal({ title, onClose, children, wide }) {
  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-slate-100/50 p-0 sm:items-center sm:p-4" role="dialog" aria-modal="true" aria-label={title}>
      <div className={`max-h-[92vh] w-full overflow-y-auto rounded-t-2xl border border-navy-600 bg-white p-5 shadow-2xl sm:rounded-2xl ${wide ? 'sm:max-w-3xl' : 'sm:max-w-lg'}`}>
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

export const chartColors = ['#0F6E73', '#F5A524', '#4F5BD5', '#D6578B', '#2BA37A', '#8E6BD1', '#E0703A', '#5BA4C9', '#A3B33B', '#7A8494']
export const chartTooltip = {
  contentStyle: { background: '#FFFFFF', border: '1px solid #D9DEE4', borderRadius: 8, color: '#101828', boxShadow: '0 8px 24px rgba(16,24,40,.12)', fontSize: 12 },
  itemStyle: { color: '#101828' },
  labelStyle: { color: '#5B6677' },
}
