import { useState } from 'react'
import { useAuth } from '../context/AuthContext'
import { AuthApi } from '../services/api'
import { Card, ErrorBox, Field } from '../components/ui'
import { errorMessage } from '../utils/format'

export default function SettingsPage() {
  const { user, setUser, logout } = useAuth()
  const [f, setF] = useState({ fullName: user.fullName, lossAlertThresholdPct: user.lossAlertThresholdPct, currentPassword: '', newPassword: '' })
  const [error, setError] = useState(null)
  const [ok, setOk] = useState(false)
  const set = (k) => (e) => setF((p) => ({ ...p, [k]: e.target.value }))

  const save = async (e) => {
    e.preventDefault()
    setOk(false)
    if (!f.fullName.trim()) return setError('Full name is required')
    if (!(Number(f.lossAlertThresholdPct) >= 0.5 && Number(f.lossAlertThresholdPct) <= 90)) return setError('Loss alert threshold must be between 0.5 and 90')
    if (f.newPassword && f.newPassword.length < 8) return setError('New password must be at least 8 characters')
    try {
      const u = await AuthApi.update({ fullName: f.fullName, lossAlertThresholdPct: Number(f.lossAlertThresholdPct), currentPassword: f.currentPassword || null, newPassword: f.newPassword || null })
      setUser(u); setError(null); setOk(true); setF((p) => ({ ...p, currentPassword: '', newPassword: '' }))
    } catch (x) { setError(errorMessage(x)) }
  }
  return (
    <div className="max-w-xl space-y-6">
      <h1 className="text-2xl font-bold">Settings</h1>
      <Card title="Profile">
        <form onSubmit={save} noValidate className="space-y-4">
          <Field label="Email" htmlFor="semail"><input id="semail" className="input opacity-60" value={user.email} disabled /></Field>
          <Field label="Full name" htmlFor="sname"><input id="sname" className="input" value={f.fullName} onChange={set('fullName')} /></Field>
          <Field label="Portfolio loss alert threshold (%)" htmlFor="sloss"><input id="sloss" type="number" step="0.5" className="input" value={f.lossAlertThresholdPct} onChange={set('lossAlertThresholdPct')} /></Field>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="Current password" htmlFor="scur"><input id="scur" type="password" className="input" autoComplete="current-password" value={f.currentPassword} onChange={set('currentPassword')} /></Field>
            <Field label="New password" htmlFor="snew"><input id="snew" type="password" className="input" autoComplete="new-password" value={f.newPassword} onChange={set('newPassword')} /></Field>
          </div>
          <ErrorBox message={error} />{ok && <p role="status" className="text-sm text-gain">Saved.</p>}
          <div className="flex gap-2"><button className="btn-primary">Save changes</button><button type="button" className="btn-ghost" onClick={logout}>Log out</button></div>
        </form>
      </Card>
    </div>
  )
}
