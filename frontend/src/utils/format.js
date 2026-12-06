export const inr = (n, digits = 2) =>
  n === null || n === undefined || Number.isNaN(Number(n))
    ? '—'
    : new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: digits, maximumFractionDigits: digits }).format(Number(n))

export const pct = (n, digits = 2) =>
  n === null || n === undefined || Number.isNaN(Number(n)) ? '—' : `${Number(n) > 0 ? '+' : ''}${Number(n).toFixed(digits)}%`

export const num = (n, digits = 2) =>
  n === null || n === undefined || Number.isNaN(Number(n)) ? '—' : Number(n).toLocaleString('en-IN', { maximumFractionDigits: digits })

export const tone = (n) => (n === null || n === undefined ? 'text-slate-400' : Number(n) > 0 ? 'text-gain' : Number(n) < 0 ? 'text-loss' : 'text-slate-300')

export const dateTime = (iso) => {
  if (!iso) return '—'
  const d = new Date(iso.endsWith('Z') || iso.includes('+') ? iso : iso + 'Z')
  return d.toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })
}

export const shortSymbol = (s) => (s || '').replace(/\.(NS|BO)$/i, '')

export const errorMessage = (e, fallback = 'Something went wrong') => {
  const d = e?.response?.data
  if (d?.errors) return Object.values(d.errors).join('. ')
  return d?.message || (e?.code === 'ERR_NETWORK' ? 'Cannot reach the server. Please try again.' : fallback)
}
