import { useEffect, useState } from 'react'
import { validateHolding } from '../utils/validation'
import { errorMessage } from '../utils/format'
import { ErrorBox, Field } from './ui'
import StockSearchBox from './StockSearchBox'
import { MarketApi } from '../services/api'

const empty = { symbol: '', companyName: '', quantity: '', avgBuyPrice: '', purchaseDate: '', sector: '' }

export default function HoldingForm({ initial, prefill, onSubmit, onCancel }) {
  const [f, setF] = useState(initial ? { ...empty, ...initial } : prefill ? { ...empty, ...prefill } : empty)
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState(null)
  const [busy, setBusy] = useState(false)
  const [quote, setQuote] = useState(null)
  useEffect(() => { if (prefill?.symbol) MarketApi.quote(prefill.symbol).then(setQuote).catch(() => {}) }, [prefill?.symbol])
  const pick = async (h) => {
    setF((p) => ({ ...p, symbol: h.symbol, companyName: h.name, sector: p.sector || h.sector || '' }))
    setQuote(null)
    try { setQuote(await MarketApi.quote(h.symbol)) } catch { /* price hint is optional */ }
  }
  const set = (k) => (e) => setF((p) => ({ ...p, [k]: e.target.value }))

  const submit = async (e) => {
    e.preventDefault()
    const v = validateHolding(f)
    setErrors(v)
    if (Object.keys(v).length) return
    setBusy(true)
    setServerError(null)
    try {
      await onSubmit({
        symbol: f.symbol.trim().toUpperCase(),
        companyName: f.companyName?.trim() || null,
        quantity: Number(f.quantity),
        avgBuyPrice: Number(f.avgBuyPrice),
        purchaseDate: f.purchaseDate,
        sector: f.sector?.trim() || null,
      })
    } catch (err) {
      setServerError(errorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={submit} noValidate className="grid grid-cols-1 gap-4 sm:grid-cols-2">
      <Field label="Stock symbol" error={errors.symbol} htmlFor="symbol">
        <StockSearchBox id="symbol" value={f.symbol} onChange={(v) => { setQuote(null); setF((p) => ({ ...p, symbol: v })) }} onPick={pick} />
        {quote?.price != null && (
          <p className="mt-1.5 text-xs text-slate-400">Current price (delayed): <span className="font-medium text-slate-200">₹{Number(quote.price).toLocaleString('en-IN')}</span>{' '}
            <button type="button" className="text-accent underline" onClick={() => setF((p) => ({ ...p, avgBuyPrice: String(quote.price) }))}>use as buy price</button></p>
        )}
      </Field>
      <Field label="Company name" htmlFor="companyName">
        <input id="companyName" className="input" placeholder="Reliance Industries" value={f.companyName} onChange={set('companyName')} />
      </Field>
      <Field label="Quantity" error={errors.quantity} htmlFor="quantity">
        <input id="quantity" type="number" step="any" min="0" className="input" value={f.quantity} onChange={set('quantity')} />
      </Field>
      <Field label="Average buying price (₹)" error={errors.avgBuyPrice} htmlFor="avgBuyPrice">
        <input id="avgBuyPrice" type="number" step="any" min="0" className="input" value={f.avgBuyPrice} onChange={set('avgBuyPrice')} />
      </Field>
      <Field label="Purchase date" error={errors.purchaseDate} htmlFor="purchaseDate">
        <input id="purchaseDate" type="date" className="input" value={f.purchaseDate} onChange={set('purchaseDate')} />
      </Field>
      <Field label="Sector" htmlFor="sector">
        <input id="sector" className="input" placeholder="e.g. Energy, IT, Banks" value={f.sector} onChange={set('sector')} />
      </Field>
      <div className="sm:col-span-2">
        <ErrorBox message={serverError} />
      </div>
      <div className="flex justify-end gap-2 sm:col-span-2">
        <button type="button" className="btn-ghost" onClick={onCancel}>Cancel</button>
        <button type="submit" className="btn-primary" disabled={busy}>{busy ? 'Saving…' : initial ? 'Save changes' : 'Add stock'}</button>
      </div>
    </form>
  )
}
