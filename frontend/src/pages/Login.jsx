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
    <div className="grid min-h-screen place-items-center bg-gradient-to-br from-navy-950 via-navy-900 to-navy-800 p-4">
      <div className="w-full max-w-md">
        <div className="mb-6 text-center">
          <span className="mx-auto mb-3 grid h-12 w-12 place-items-center rounded-xl bg-gradient-to-br from-accent to-accent-blue"><Activity /></span>
          <h1 className="text-2xl font-bold">InvestIQ</h1>
          <p className="mt-1 text-sm text-slate-400">Understand Your Investments. Measure Your Risk. Analyze the Market.</p>
        </div>
        <form onSubmit={submit} noValidate className="card space-y-4" aria-label={isRegister ? 'Create account' : 'Sign in'}>
          <h2 className="text-lg font-semibold">{isRegister ? 'Create your account' : 'Welcome back'}</h2>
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
          <button type="submit" className="btn-primary w-full" disabled={busy}>{busy ? 'Please wait…' : isRegister ? 'Create account' : 'Sign in'}</button>
          <p className="text-center text-sm text-slate-400">
            {isRegister ? 'Already have an account?' : 'New to InvestIQ?'}{' '}
            <Link className="text-accent underline" to={isRegister ? '/login' : '/register'}>{isRegister ? 'Sign in' : 'Create an account'}</Link>
          </p>
        </form>
        <p className="mt-4 text-center text-xs text-slate-500">InvestIQ is an analytics tool, not investment advice.</p>
      </div>
    </div>
  )
}
