import { describe, expect, it } from 'vitest'
import { dateTime, errorMessage, inr, pct, shortSymbol, tone } from '../utils/format'
import { validateAuth, validateHolding } from '../utils/validation'

describe('format helpers', () => {
  it('formats rupees and handles missing values without inventing numbers', () => {
    expect(inr(1234.5)).toContain('1,234.50')
    expect(inr(null)).toBe('—')
    expect(pct(5.234)).toBe('+5.23%')
    expect(pct(-2)).toBe('-2.00%')
    expect(pct(undefined)).toBe('—')
  })
  it('colours gains green and losses red', () => {
    expect(tone(1)).toBe('text-gain')
    expect(tone(-1)).toBe('text-loss')
    expect(tone(null)).toBe('text-slate-400')
  })
  it('strips exchange suffix', () => expect(shortSymbol('RELIANCE.NS')).toBe('RELIANCE'))
  it('extracts API validation messages', () => {
    expect(errorMessage({ response: { data: { errors: { email: 'bad email' } } } })).toBe('bad email')
    expect(errorMessage({ code: 'ERR_NETWORK' })).toMatch(/Cannot reach/)
  })
  it('formats a date', () => expect(dateTime('2026-12-01T10:00:00')).not.toBe('—'))
})

describe('validation', () => {
  const good = { symbol: 'TCS', quantity: '5', avgBuyPrice: '100', purchaseDate: '2024-01-01' }
  it('accepts a valid holding', () => expect(validateHolding(good)).toEqual({}))
  it('rejects bad holdings', () => {
    const e = validateHolding({ symbol: '', quantity: '-1', avgBuyPrice: '0', purchaseDate: '2999-01-01' })
    expect(Object.keys(e).sort()).toEqual(['avgBuyPrice', 'purchaseDate', 'quantity', 'symbol'])
  })
  it('validates registration', () => {
    expect(validateAuth({ email: 'x', password: 'short', fullName: '' }, 'register')).toHaveProperty('email')
    expect(validateAuth({ email: 'a@b.co', password: 'longenough', fullName: 'A' }, 'register')).toEqual({})
    expect(validateAuth({ email: 'a@b.co', password: 'x' }, 'login')).toEqual({})
  })
})
