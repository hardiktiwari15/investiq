import { useState } from 'react'
import { Trash2 } from 'lucide-react'
import useFetch from '../hooks/useFetch'
import { WatchApi } from '../services/api'
import StockSearchBox from '../components/StockSearchBox'
import { Card, DataStamp, Empty, ErrorBox, Field, Spinner } from '../components/ui'
import { errorMessage, inr, pct, shortSymbol, tone } from '../utils/format'

export default function Watchlist() {
  const { data, loading, error, reload } = useFetch(WatchApi.list, [])
  const [f, setF] = useState({ symbol: '', targetPrice: '' })
  const [formError, setFormError] = useState(null)
  const [edit, setEdit] = useState({})

  const add = async (e) => {
    e.preventDefault()
    if (!f.symbol.trim()) return setFormError('Stock symbol is required')
    if (f.targetPrice !== '' && !(Number(f.targetPrice) > 0)) return setFormError('Target price must be greater than 0')
    try { await WatchApi.add({ symbol: f.symbol.trim(), targetPrice: f.targetPrice === '' ? null : Number(f.targetPrice) }); setF({ symbol: '', targetPrice: '' }); setFormError(null); reload() }
    catch (x) { setFormError(errorMessage(x)) }
  }
  const saveTarget = async (w) => {
    const v = edit[w.id]; if (v === undefined) return
    try { await WatchApi.setTarget(w.id, v === '' ? null : Number(v)); setEdit(({ [w.id]: _, ...rest }) => rest); reload() } catch (x) { setFormError(errorMessage(x)) }
  }
  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">Watchlist</h1>
      <Card title="Track a stock">
        <form onSubmit={add} className="grid gap-3 sm:grid-cols-[1fr_1fr_auto]" noValidate>
          <Field label="Symbol" htmlFor="wsym"><StockSearchBox id="wsym" value={f.symbol} onChange={(v) => setF({ ...f, symbol: v })} onPick={(h) => setF({ ...f, symbol: h.symbol })} /></Field>
          <Field label="Target price (₹, optional)" htmlFor="wtarget"><input id="wtarget" type="number" step="any" className="input" value={f.targetPrice} onChange={(e) => setF({ ...f, targetPrice: e.target.value })} /></Field>
          <div className="flex items-end"><button className="btn-primary w-full">Add</button></div>
        </form>
        <div className="mt-3"><ErrorBox message={formError} /></div>
        <p className="mt-2 text-xs text-slate-500">Target price shows your distance to the level. For a notification when a price is reached, create a price alert.</p>
      </Card>
      {loading && <Spinner />}<ErrorBox message={error} onRetry={reload} />
      {data && <Card>{data.length === 0 ? <Empty>Your watchlist is empty.</Empty> : (
        <div className="overflow-x-auto"><table className="min-w-full"><thead className="border-b border-navy-600/60"><tr>{['Stock', 'Price', 'Day', 'Target', 'To target', ''].map((h) => <th key={h} className="th">{h}</th>)}</tr></thead>
          <tbody className="divide-y divide-navy-600/40">{data.map((w) => (
            <tr key={w.id}><td className="td"><p className="font-medium">{shortSymbol(w.symbol)}</p><p className="text-xs text-slate-400">{w.companyName}</p></td>
              <td className="td">{w.price ? <>{inr(w.price)}<br /><DataStamp asOf={w.priceAsOf} status={w.priceStatus} /></> : <span className="text-xs text-amber-300">No price available</span>}</td>
              <td className={`td ${tone(w.changePct)}`}>{pct(w.changePct)}</td>
              <td className="td"><input aria-label={`Target for ${w.symbol}`} type="number" step="any" className="input !w-28 !py-1" value={edit[w.id] ?? w.targetPrice ?? ''} onChange={(e) => setEdit({ ...edit, [w.id]: e.target.value })} onBlur={() => saveTarget(w)} /></td>
              <td className={`td ${tone(w.distanceToTargetPct)}`}>{pct(w.distanceToTargetPct)}</td>
              <td className="td"><button className="rounded p-1.5 text-loss hover:bg-loss/10" aria-label={`Remove ${w.symbol}`} onClick={async () => { await WatchApi.remove(w.id); reload() }}><Trash2 size={15} /></button></td></tr>))}</tbody></table></div>)}</Card>}
    </div>
  )
}
