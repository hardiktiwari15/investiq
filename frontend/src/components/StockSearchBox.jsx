import { useEffect, useRef, useState } from 'react'
import { Loader2, Search } from 'lucide-react'
import { MarketApi } from '../services/api'

/**
 * Text input with a stock-name typeahead (NSE/BSE via the backend).
 * `value`/`onChange` is the raw text, so typing a symbol by hand always still works. `onPick(hit)` fires when a result is chosen.
 */
export default function StockSearchBox({ id, value, onChange, onPick, searchTerm, ariaLabel, placeholder = 'Search a stock, e.g. Tata, Reliance' }) {
  const [hits, setHits] = useState([])
  const [open, setOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const [searched, setSearched] = useState(false)
  const seq = useRef(0)
  const box = useRef(null)

  useEffect(() => {
    const q = (searchTerm ?? value ?? '').trim()
    if (q.length < 2 || !open) { setHits([]); setSearched(false); return undefined }
    const my = ++seq.current
    const t = setTimeout(async () => {
      setBusy(true)
      try {
        const r = await MarketApi.search(q)
        if (my === seq.current) { setHits(Array.isArray(r) ? r : []); setSearched(true) }
      } catch { if (my === seq.current) { setHits([]); setSearched(true) } } finally { if (my === seq.current) setBusy(false) }
    }, 300)
    return () => clearTimeout(t)
  }, [value, searchTerm, open])

  useEffect(() => {
    const close = (e) => { if (box.current && !box.current.contains(e.target)) setOpen(false) }
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [])

  const pick = (h) => { setOpen(false); setHits([]); onPick(h) }

  return (
    <div ref={box} className="relative">
      <Search size={15} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-slate-500" aria-hidden />
      <input id={id} aria-label={ariaLabel} className="input !pl-9" autoComplete="off" placeholder={placeholder} value={value}
        onChange={(e) => { onChange(e.target.value); setOpen(true) }} onFocus={() => setOpen(true)}
        onKeyDown={(e) => { if (e.key === 'Escape') setOpen(false) }} />
      {busy && <Loader2 size={15} className="absolute right-3 top-1/2 -translate-y-1/2 animate-spin text-slate-500" aria-hidden />}
      {open && (searchTerm ?? value ?? '').trim().length >= 2 && (hits.length > 0 || (searched && !busy)) && (
        <ul role="listbox" className="absolute z-30 mt-1 max-h-72 w-full overflow-auto rounded-lg border border-navy-600 bg-navy-800 py-1 shadow-xl shadow-black/40">
          {hits.map((h) => (
            <li key={h.symbol} role="option" aria-selected="false">
              <button type="button" onClick={() => pick(h)} className="flex w-full items-center justify-between gap-3 px-3 py-2 text-left hover:bg-navy-700">
                <span className="min-w-0"><span className="block truncate text-sm font-medium text-slate-100">{h.name}</span>
                  <span className="block text-xs text-slate-400">{h.symbol}{h.sector ? ` · ${h.sector}` : ''}</span></span>
                <span className="shrink-0 rounded bg-accent/15 px-1.5 py-0.5 text-[10px] font-semibold text-accent">{h.exchange}</span>
              </button>
            </li>
          ))}
          {hits.length === 0 && <li className="px-3 py-2 text-xs text-slate-400">No NSE/BSE stock found. You can still type the symbol yourself.</li>}
        </ul>
      )}
    </div>
  )
}
