import { useState } from 'react'
import { BellRing, Trash2 } from 'lucide-react'
import useFetch from '../hooks/useFetch'
import { AlertApi } from '../services/api'
import { Badge, Card, Empty, ErrorBox, Field, Spinner } from '../components/ui'
import { dateTime, errorMessage, inr, shortSymbol } from '../utils/format'

const typeColor = { PRICE_ALERT: 'violet', PORTFOLIO_LOSS: 'red', NEWS_ALERT: 'amber' }

export default function Alerts() {
  const alerts = useFetch(AlertApi.list, [])
  const notes = useFetch(AlertApi.notifications, [])
  const [f, setF] = useState({ symbol: '', targetPrice: '', direction: 'ABOVE' })
  const [formError, setFormError] = useState(null)
  const [msg, setMsg] = useState(null)

  const create = async (e) => {
    e.preventDefault()
    if (!f.symbol.trim()) return setFormError('Stock symbol is required')
    if (!(Number(f.targetPrice) > 0)) return setFormError('Target price must be greater than 0')
    try { await AlertApi.create({ ...f, symbol: f.symbol.trim(), targetPrice: Number(f.targetPrice) }); setF({ ...f, symbol: '', targetPrice: '' }); setFormError(null); alerts.reload() }
    catch (x) { setFormError(errorMessage(x)) }
  }
  const check = async () => {
    try { const r = await AlertApi.evaluate(); setMsg(r.created ? `${r.created} new notification(s)` : 'Nothing triggered right now'); alerts.reload(); notes.reload() } catch (x) { setMsg(errorMessage(x)) }
  }
  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-2"><h1 className="text-2xl font-bold">Alerts</h1>
        <button className="btn-ghost" onClick={check}><BellRing size={16} /> Check now</button></div>
      {msg && <p role="status" className="text-sm text-slate-300">{msg}</p>}
      <p className="text-xs text-slate-400">Alerts are checked automatically about every 15 minutes against delayed prices, and are never triggered by stale stored prices. You are also notified when your portfolio loss passes your threshold (Settings) and when strongly negative news appears about your holdings.</p>
      <Card title="New price alert">
        <form onSubmit={create} noValidate className="grid gap-3 sm:grid-cols-4">
          <Field label="Symbol" htmlFor="asym"><input id="asym" className="input" value={f.symbol} onChange={(e) => setF({ ...f, symbol: e.target.value })} /></Field>
          <Field label="Notify me when price is" htmlFor="adir"><select id="adir" className="input" value={f.direction} onChange={(e) => setF({ ...f, direction: e.target.value })}><option value="ABOVE">At or above</option><option value="BELOW">At or below</option></select></Field>
          <Field label="Target price (₹)" htmlFor="aprice"><input id="aprice" type="number" step="any" className="input" value={f.targetPrice} onChange={(e) => setF({ ...f, targetPrice: e.target.value })} /></Field>
          <div className="flex items-end"><button className="btn-primary w-full">Create alert</button></div>
        </form>
        <div className="mt-3"><ErrorBox message={formError} /></div>
      </Card>
      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Your alerts">{alerts.loading ? <Spinner /> : alerts.error ? <ErrorBox message={alerts.error} onRetry={alerts.reload} /> : alerts.data.length === 0 ? <Empty>No alerts yet.</Empty> : (
          <ul className="divide-y divide-navy-600/60">{alerts.data.map((a) => (
            <li key={a.id} className="flex items-center justify-between py-2 text-sm"><div>{shortSymbol(a.symbol)} {a.direction === 'ABOVE' ? '≥' : '≤'} {inr(a.targetPrice)}
              <p className="text-xs text-slate-400">{a.active ? 'Active' : `Triggered ${dateTime(a.triggeredAt)}`}</p></div>
              <button className="rounded p-1.5 text-loss hover:bg-loss/10" aria-label={`Delete alert ${a.symbol}`} onClick={async () => { await AlertApi.remove(a.id); alerts.reload() }}><Trash2 size={15} /></button></li>))}</ul>)}</Card>
        <Card title="Notifications" action={notes.data?.some((n) => !n.read) && <button className="text-xs text-accent underline" onClick={async () => { await AlertApi.markAllRead(); notes.reload() }}>Mark all read</button>}>
          {notes.loading ? <Spinner /> : notes.error ? <ErrorBox message={notes.error} onRetry={notes.reload} /> : notes.data.length === 0 ? <Empty>No notifications.</Empty> : (
            <ul className="divide-y divide-navy-600/60">{notes.data.map((n) => (
              <li key={n.id} className={`py-2 text-sm ${n.read ? 'opacity-60' : ''}`}><Badge color={typeColor[n.type] || 'slate'}>{n.type.replace('_', ' ')}</Badge> <span>{n.message}</span>
                <p className="text-xs text-slate-400">{dateTime(n.createdAt)}</p></li>))}</ul>)}</Card>
      </div>
    </div>
  )
}
