import { useMemo, useRef, useState } from 'react'
import { Download, Pencil, Plus, Search, Trash2, Upload } from 'lucide-react'
import useFetch from '../hooks/useFetch'
import { PortfolioApi } from '../services/api'
import { Badge, Card, DataStamp, Empty, ErrorBox, Modal, Notice, Spinner } from '../components/ui'
import HoldingForm from '../components/HoldingForm'
import StockSearchBox from '../components/StockSearchBox'
import { errorMessage, inr, num, pct, shortSymbol, tone } from '../utils/format'

export default function Portfolio() {
  const { data, loading, error, reload } = useFetch(PortfolioApi.summary, [])
  const [q, setQ] = useState('')
  const [sector, setSector] = useState('')
  const [sort, setSort] = useState('symbol')
  const [modal, setModal] = useState(null) // {type:'add'|'edit'|'import', holding}
  const [actionError, setActionError] = useState(null)

  const rows = useMemo(() => {
    if (!data) return []
    let r = data.holdings.filter((h) => `${h.symbol} ${h.companyName || ''}`.toLowerCase().includes(q.toLowerCase()) && (!sector || h.sector === sector))
    const by = {
      symbol: (a, b) => a.symbol.localeCompare(b.symbol),
      returnDesc: (a, b) => (b.returnPct ?? -Infinity) - (a.returnPct ?? -Infinity),
      returnAsc: (a, b) => (a.returnPct ?? Infinity) - (b.returnPct ?? Infinity),
      value: (a, b) => (b.currentValue ?? b.invested) - (a.currentValue ?? a.invested),
    }[sort]
    return [...r].sort(by)
  }, [data, q, sector, sort])

  const sectors = useMemo(() => [...new Set((data?.holdings || []).map((h) => h.sector).filter(Boolean))].sort(), [data])

  const remove = async (h) => {
    if (!window.confirm(`Delete ${h.symbol} from your portfolio?`)) return
    try { await PortfolioApi.remove(h.id); setActionError(null); reload() } catch (e) { setActionError(errorMessage(e)) }
  }
  const download = async () => {
    try {
      const blob = await PortfolioApi.report()
      const url = URL.createObjectURL(blob)
      const a = Object.assign(document.createElement('a'), { href: url, download: 'investiq-portfolio-report.csv' })
      a.click()
      URL.revokeObjectURL(url)
    } catch (e) { setActionError(errorMessage(e)) }
  }
  const done = () => { setModal(null); reload() }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-bold">My Portfolio</h1>
        <div className="flex flex-wrap gap-2">
          <button className="btn-ghost" onClick={() => setModal({ type: 'import' })}><Upload size={16} /> Import CSV</button>
          <button className="btn-ghost" onClick={download}><Download size={16} /> Report</button>
          <button className="btn-primary" onClick={() => setModal({ type: 'add' })}><Plus size={16} /> Add stock</button>
        </div>
      </div>
      <ErrorBox message={actionError} />
      {loading && <Spinner />}
      <ErrorBox message={error} onRetry={reload} />
      {data && (
        <>
          <Notice>{data.priceNote}</Notice>
          <Card>
            <div className="mb-4 grid gap-3 sm:grid-cols-3">
              <StockSearchBox ariaLabel="Search stocks" value={q} onChange={setQ} placeholder="Search your stocks, or find a new one (e.g. Tata) to add"
                onPick={(h) => { setQ(''); setModal({ type: 'add', prefill: { symbol: h.symbol, companyName: h.name, sector: h.sector || '' } }) }} />
              <select aria-label="Filter by sector" className="input" value={sector} onChange={(e) => setSector(e.target.value)}>
                <option value="">All sectors</option>{sectors.map((s) => <option key={s}>{s}</option>)}
              </select>
              <select aria-label="Sort" className="input" value={sort} onChange={(e) => setSort(e.target.value)}>
                <option value="symbol">Sort: Symbol</option><option value="returnDesc">Sort: Best return</option>
                <option value="returnAsc">Sort: Worst return</option><option value="value">Sort: Value</option>
              </select>
            </div>
            {rows.length === 0 ? <Empty>{data.holdings.length ? 'No stocks match your filters.' : 'No holdings yet. Add a stock or import a CSV.'}</Empty> : (
              <div className="overflow-x-auto">
                <table className="min-w-full">
                  <thead className="border-b border-navy-600/60"><tr>
                    {['Stock', 'Sector', 'Qty', 'Avg price', 'Price', 'Invested', 'Value', 'P/L', 'Return', 'Day', ''].map((h) => <th key={h} className="th">{h}</th>)}
                  </tr></thead>
                  <tbody className="divide-y divide-navy-600/40">
                    {rows.map((h) => (
                      <tr key={h.id} className="hover:bg-navy-700/40">
                        <td className="td"><p className="font-medium">{shortSymbol(h.symbol)}</p><p className="text-xs text-slate-400">{h.companyName}</p></td>
                        <td className="td">{h.sector ? <Badge color="violet">{h.sector}</Badge> : '—'}</td>
                        <td className="td">{num(h.quantity, 4)}</td>
                        <td className="td">{inr(h.avgBuyPrice)}</td>
                        <td className="td">{h.currentPrice ? <>{inr(h.currentPrice)}<br /><DataStamp asOf={h.priceAsOf} status={h.priceStatus} /></> : <Badge color="amber">No price</Badge>}</td>
                        <td className="td">{inr(h.invested)}</td>
                        <td className="td">{inr(h.currentValue)}</td>
                        <td className={`td ${tone(h.profitLoss)}`}>{inr(h.profitLoss)}</td>
                        <td className={`td font-medium ${tone(h.returnPct)}`}>{pct(h.returnPct)}</td>
                        <td className={`td ${tone(h.dayChangePct)}`}>{pct(h.dayChangePct)}</td>
                        <td className="td">
                          <button className="rounded p-1.5 text-slate-400 hover:bg-navy-600" aria-label={`Edit ${h.symbol}`} onClick={() => setModal({ type: 'edit', holding: h })}><Pencil size={15} /></button>
                          <button className="rounded p-1.5 text-loss hover:bg-loss/10" aria-label={`Delete ${h.symbol}`} onClick={() => remove(h)}><Trash2 size={15} /></button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                  <tfoot className="border-t border-navy-600"><tr className="font-semibold">
                    <td className="td" colSpan={5}>Total</td><td className="td">{inr(data.totalInvestment)}</td><td className="td">{inr(data.currentValue)}</td>
                    <td className={`td ${tone(data.profitLoss)}`}>{inr(data.profitLoss)}</td><td className={`td ${tone(data.returnPct)}`}>{pct(data.returnPct)}</td><td colSpan={2} />
                  </tr></tfoot>
                </table>
              </div>
            )}
          </Card>
        </>
      )}
      {modal?.type === 'add' && <Modal title="Add stock" onClose={() => setModal(null)}><HoldingForm prefill={modal.prefill} onCancel={() => setModal(null)} onSubmit={async (d) => { await PortfolioApi.add(d); done() }} /></Modal>}
      {modal?.type === 'edit' && <Modal title={`Edit ${shortSymbol(modal.holding.symbol)}`} onClose={() => setModal(null)}>
        <HoldingForm initial={{ ...modal.holding, quantity: String(modal.holding.quantity), avgBuyPrice: String(modal.holding.avgBuyPrice), sector: modal.holding.sector || '', companyName: modal.holding.companyName || '' }}
          onCancel={() => setModal(null)} onSubmit={async (d) => { await PortfolioApi.update(modal.holding.id, d); done() }} /></Modal>}
      {modal?.type === 'import' && <ImportModal onClose={() => setModal(null)} onDone={done} />}
    </div>
  )
}

function ImportModal({ onClose, onDone }) {
  const [preview, setPreview] = useState(null)
  const [report, setReport] = useState(null)
  const [err, setErr] = useState(null)
  const [busy, setBusy] = useState(false)
  const input = useRef()

  const choose = async (e) => {
    const file = e.target.files?.[0]
    if (!file) return
    setErr(null); setPreview(null); setBusy(true)
    try { setPreview(await PortfolioApi.preview(file)) } catch (x) { setErr(errorMessage(x, 'Could not read the CSV file')) } finally { setBusy(false) }
  }
  const confirm = async () => {
    setBusy(true); setErr(null)
    try { setReport(await PortfolioApi.confirm(preview.rows.filter((r) => r.valid).map((r) => r.data))) } catch (x) { setErr(errorMessage(x)) } finally { setBusy(false) }
  }

  if (report) return (
    <Modal title="Import report" onClose={onDone}>
      <p className="text-sm"><span className="text-gain font-semibold">{report.imported} imported</span> · <span className={report.rejected ? 'text-loss font-semibold' : ''}>{report.rejected} rejected</span></p>
      {report.errors.map((e) => <p key={e} className="mt-1 text-xs text-loss">{e}</p>)}
      <div className="mt-4 flex justify-end"><button className="btn-primary" onClick={onDone}>Done</button></div>
    </Modal>
  )
  return (
    <Modal title="Import portfolio from CSV" onClose={onClose} wide>
      <div className="space-y-4">
        <Notice>Required columns: <code>symbol, quantity, avg_buy_price, purchase_date</code>. Optional: <code>company_name, sector</code>. Dates: yyyy-MM-dd, dd-MM-yyyy or dd/MM/yyyy. Max 1000 rows, 1 MB.</Notice>
        <input ref={input} type="file" accept=".csv,text/csv" onChange={choose} aria-label="CSV file" className="block w-full text-sm text-slate-300 file:mr-3 file:rounded-lg file:border-0 file:bg-accent file:px-4 file:py-2 file:text-white" />
        {busy && <Spinner />}
        <ErrorBox message={err} />
        {preview?.missingColumns.length > 0 && <ErrorBox message={`Missing required column(s): ${preview.missingColumns.join(', ')}`} />}
        {preview && preview.missingColumns.length === 0 && (
          <>
            <p className="text-sm"><span className="text-gain">{preview.validCount} valid</span> · <span className={preview.invalidCount ? 'text-loss' : ''}>{preview.invalidCount} invalid</span> (invalid rows are skipped)</p>
            <div className="max-h-64 overflow-auto rounded-lg border border-navy-600">
              <table className="min-w-full text-sm"><thead><tr>{['Row', 'Symbol', 'Qty', 'Price', 'Date', 'Status'].map((h) => <th key={h} className="th">{h}</th>)}</tr></thead>
                <tbody className="divide-y divide-navy-600/40">{preview.rows.map((r) => (
                  <tr key={r.rowNumber}><td className="td">{r.rowNumber}</td><td className="td">{r.data?.symbol || '—'}</td><td className="td">{r.data?.quantity ?? '—'}</td><td className="td">{r.data?.avgBuyPrice ?? '—'}</td><td className="td">{r.data?.purchaseDate || '—'}</td>
                    <td className="td whitespace-normal">{r.valid ? <Badge color="green">OK</Badge> : <span className="text-xs text-loss">{r.errors.join('; ')}</span>}</td></tr>))}</tbody></table>
            </div>
            <div className="flex justify-end gap-2"><button className="btn-ghost" onClick={onClose}>Cancel</button>
              <button className="btn-primary" disabled={!preview.validCount || busy} onClick={confirm}>Import {preview.validCount} holding(s)</button></div>
          </>
        )}
      </div>
    </Modal>
  )
}
