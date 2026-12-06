import { useState } from 'react'
import { AnalyticsApi } from '../services/api'
import StockSearchBox from '../components/StockSearchBox'
import { Badge, Card, Empty, ErrorBox, Field, Notice, Spinner } from '../components/ui'
import { errorMessage, num, pct, shortSymbol, tone } from '../utils/format'

const initial = { symbols: '', rsiMin: '', rsiMax: '', crossover: '', volumeRatioMin: '', within52wHighPct: '', within52wLowPct: '', perf1mMin: '', perf1mMax: '' }

export default function Scanner() {
  const [f, setF] = useState(initial)
  const [res, setRes] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)
  const set = (k) => (e) => setF((p) => ({ ...p, [k]: e.target.value }))
  const n = (v) => (v === '' ? null : Number(v))

  const run = async (e) => {
    e.preventDefault()
    setBusy(true); setError(null)
    try {
      setRes(await AnalyticsApi.scan({
        symbols: f.symbols.split(/[\s,]+/).filter(Boolean), rsiMin: n(f.rsiMin), rsiMax: n(f.rsiMax), crossover: f.crossover || null,
        volumeRatioMin: n(f.volumeRatioMin), within52wHighPct: n(f.within52wHighPct), within52wLowPct: n(f.within52wLowPct), perf1mMin: n(f.perf1mMin), perf1mMax: n(f.perf1mMax),
      }))
    } catch (x) { setError(errorMessage(x)) } finally { setBusy(false) }
  }
  const num_ = (id, label, ph) => <Field label={label} htmlFor={id}><input id={id} type="number" step="any" className="input" placeholder={ph} value={f[id]} onChange={set(id)} /></Field>

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">Stock Scanner</h1>
      <Card title="Filters">
        <form onSubmit={run} className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="sm:col-span-2 lg:col-span-4"><Field label="Symbols (optional, comma separated, max 30)" htmlFor="symbols">
            <StockSearchBox id="symbols" value={f.symbols} searchTerm={f.symbols.split(/[\s,]+/).pop()} placeholder="Search a stock by name to add it, or leave empty to scan your holdings + watchlist"
              onChange={(v) => setF((p) => ({ ...p, symbols: v }))}
              onPick={(h) => setF((p) => ({ ...p, symbols: p.symbols.replace(/[^\s,]*$/, '') + h.symbol + ', ' }))} /></Field></div>
          {num_('rsiMin', 'RSI(14) min', 'e.g. 0')}{num_('rsiMax', 'RSI(14) max', 'e.g. 30 = oversold')}
          <Field label="SMA20/SMA50 crossover (last 5 days)" htmlFor="crossover"><select id="crossover" className="input" value={f.crossover} onChange={set('crossover')}>
            <option value="">Any</option><option value="GOLDEN">Golden cross (bullish)</option><option value="DEATH">Death cross (bearish)</option></select></Field>
          {num_('volumeRatioMin', 'Volume ≥ × 20d avg', 'e.g. 1.5')}
          {num_('within52wHighPct', 'Within % of 52w high', 'e.g. 5')}{num_('within52wLowPct', 'Within % of 52w low', 'e.g. 10')}
          {num_('perf1mMin', '1-month return min %', '')}{num_('perf1mMax', '1-month return max %', '')}
          <div className="flex items-end gap-2 sm:col-span-2 lg:col-span-4">
            <button className="btn-primary" disabled={busy}>{busy ? 'Scanning…' : 'Run scan'}</button>
            <button type="button" className="btn-ghost" onClick={() => { setF(initial); setRes(null) }}>Reset</button>
          </div>
        </form>
      </Card>
      <ErrorBox message={error} />
      {busy && <Spinner label="Scanning (fetching delayed prices)…" />}
      {res && !busy && (<>
        <p className="text-xs text-slate-400">Universe: {res.universe}. Data is delayed daily data.</p>
        {res.failedSymbols.length > 0 && <Notice kind="warn">No data for: {res.failedSymbols.map(shortSymbol).join(', ')}</Notice>}
        <Card>{res.rows.length === 0 ? <Empty>No stocks match these filters.</Empty> : (
          <div className="overflow-x-auto"><table className="min-w-full"><thead className="border-b border-navy-600/60"><tr>{['Stock', 'Price', 'RSI(14)', 'SMA20', 'SMA50', 'Crossover', 'Vol ratio', 'vs 52w high', 'vs 52w low', '1M'].map((h) => <th key={h} className="th">{h}</th>)}</tr></thead>
            <tbody className="divide-y divide-navy-600/40">{res.rows.map((r) => (
              <tr key={r.symbol}><td className="td font-medium">{shortSymbol(r.symbol)}</td><td className="td">{num(r.price)}</td>
                <td className="td">{r.rsi14 == null ? '—' : <Badge color={r.rsi14 > 70 ? 'red' : r.rsi14 < 30 ? 'green' : 'slate'}>{r.rsi14}</Badge>}</td>
                <td className="td">{num(r.sma20)}</td><td className="td">{num(r.sma50)}</td>
                <td className="td">{r.crossover ? <Badge color={r.crossover === 'GOLDEN' ? 'green' : 'red'}>{r.crossover}</Badge> : '—'}</td>
                <td className="td">{num(r.volumeRatio)}×</td><td className={`td ${tone(r.pctFrom52wHigh)}`}>{pct(r.pctFrom52wHigh)}</td><td className={`td ${tone(r.pctFrom52wLow)}`}>{pct(r.pctFrom52wLow)}</td><td className={`td ${tone(r.perf1mPct)}`}>{pct(r.perf1mPct)}</td></tr>))}</tbody></table></div>)}</Card>
      </>)}
    </div>
  )
}
