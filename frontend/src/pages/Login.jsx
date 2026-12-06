import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { Activity } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { validateAuth } from '../utils/validation'
import { errorMessage } from '../utils/format'
import { ErrorBox, Field } from '../components/ui'

export default function Login({ mode }) {
  const { user, login, register } = useAuth()
  const nav = useNavigate()
  const loc = useLocation()
  const [f, setF] = useState({ email: '', password: '', fullName: '' })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState(null)
  const [busy, setBusy] = useState(false)
  const isRegister = mode === 'register'
  if (user) return <Navigate to="/" replace />

  const submit = async (e) => {
    e.preventDefault()
    const v = validateAuth(f, mode)
    setErrors(v)
    if (Object.keys(v).length) return
    setBusy(true)
    setServerError(null)
    try {
      await (isRegister ? register(f) : login({ email: f.email, password: f.password }))
      nav(loc.state?.from?.pathname || '/', { replace: true })
    } catch (err) {
      setServerError(errorMessage(err, 'Could not sign in'))
    } finally {
      setBusy(false)
    }
  }
  const set = (k) => (e) => setF((p) => ({ ...p, [k]: e.target.value }))

  return (
    <div className="grid min-h-screen lg:grid-cols-[1.05fr_1fr]">
      <aside className="relative hidden flex-col justify-between overflow-hidden bg-navy-950 p-12 text-white lg:flex">
        <div className="flex items-center gap-2.5">
          <span className="grid h-9 w-9 place-items-center rounded-lg bg-gold text-navy-950"><Activity size={20} strokeWidth={2.5} /></span>
          <span className="font-display text-2xl font-bold tracking-tight">InvestIQ</span>
        </div>
        <div>
          <h2 className="font-display max-w-md text-5xl font-extrabold leading-[1.05] tracking-tight">See how risky your stocks really are.</h2>
          <p className="mt-5 max-w-sm text-base text-white/65">Add your holdings and get a plain-language risk score, what is driving it, and the news around the companies you own.</p>
          <div className="mt-10 max-w-sm" aria-hidden="true">
            <div className="flex justify-between text-xs text-white/50"><span>Low</span><span>Moderate</span><span>High</span></div>
            <div className="relative mt-2 h-2.5 rounded-full" style={{ background: 'linear-gradient(90deg,#0E8F5E 0%,#F5A524 55%,#D23B3B 100%)' }}>
              <span className="absolute -top-1.5 h-5 w-1.5 rounded-full bg-white shadow" style={{ left: '68%' }} />
            </div>
            <p className="mt-3 font-display text-sm text-white/80">Example: a portfolio holding mostly one stock scores high.</p>
          </div>
        </div>
        <p className="text-xs text-white/40">Prices are delayed. InvestIQ is an analytics tool, not investment advice.</p>
      </aside>
      <main className="grid place-items-center p-5 sm:p-10">
        <div className="w-full max-w-sm">
          <div className="mb-8 flex items-center gap-2.5 lg:hidden">
            <span className="grid h-9 w-9 place-items-center rounded-lg bg-navy-950 text-gold"><Activity size={20} strokeWidth={2.5} /></span>
            <span className="font-display text-2xl font-bold tracking-tight">InvestIQ</span>
          </div>
          <h1 className="font-display text-3xl font-bold tracking-tight">{isRegister ? 'Create your account' : 'Welcome back'}</h1>
          <p className="mt-1.5 text-sm text-slate-400">{isRegister ? 'It takes a minute. Then add your first stock.' : 'Sign in to see your portfolio.'}</p>
          <form onSubmit={submit} noValidate className="mt-7 space-y-4" aria-label={isRegister ? 'Create account' : 'Sign in'}>
            {isRegister && (
              <Field label="Full name" error={errors.fullName} htmlFor="fullName">
                <input id="fullName" className="input" value={f.fullName} onChange={set('fullName')} autoComplete="name" />
              </Field>
            )}
            <Field label="Email" error={errors.email} htmlFor="email">
              <input id="email" type="email" className="input" value={f.email} onChange={set('email')} autoComplete="email" />
            </Field>
            <Field label="Password" error={errors.password} htmlFor="password">
              <input id="password" type="password" className="input" value={f.password} onChange={set('password')} autoComplete={isRegister ? 'new-password' : 'current-password'} />
            </Field>
            <ErrorBox message={serverError} />
            <button type="submit" className="btn-primary w-full !py-2.5" disabled={busy}>{busy ? 'Please wait…' : isRegister ? 'Create account' : 'Sign in'}</button>
          </form>
          <p className="mt-6 text-sm text-slate-400">
            {isRegister ? 'Already have an account?' : 'New to InvestIQ?'}{' '}
            <Link className="font-semibold text-accent underline" to={isRegister ? '/login' : '/register'}>{isRegister ? 'Sign in' : 'Create an account'}</Link>
          </p>
        </div>
      </main>
    </div>
  )
}
