/** Client-side validation mirrors the backend rules (the backend remains the source of truth). */
export function validateHolding(f) {
  const e = {}
  if (!f.symbol?.trim()) e.symbol = 'Stock symbol is required'
  else if (!/^[A-Za-z0-9&.\-^]{1,30}$/.test(f.symbol.trim())) e.symbol = 'Use letters, numbers, & . - only'
  if (!(Number(f.quantity) > 0)) e.quantity = 'Quantity must be greater than 0'
  if (!(Number(f.avgBuyPrice) > 0)) e.avgBuyPrice = 'Price must be greater than 0'
  if (!f.purchaseDate) e.purchaseDate = 'Purchase date is required'
  else if (f.purchaseDate > new Date().toISOString().slice(0, 10)) e.purchaseDate = 'Purchase date cannot be in the future'
  return e
}

export function validateAuth({ email, password, fullName }, mode) {
  const e = {}
  if (!/^\S+@\S+\.\S+$/.test(email || '')) e.email = 'Enter a valid email address'
  if (!password) e.password = 'Password is required'
  else if (mode === 'register' && (password.length < 8 || password.length > 72)) e.password = 'Password must be 8-72 characters'
  if (mode === 'register' && !fullName?.trim()) e.fullName = 'Full name is required'
  return e
}
