import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import HoldingForm from '../components/HoldingForm'
import ProtectedRoute from '../components/ProtectedRoute'
import RiskGauge from '../components/RiskGauge'
import { StatCard } from '../components/ui'
import Login from '../pages/Login'
import { AuthProvider } from '../context/AuthContext'
import * as authCtx from '../context/AuthContext'

describe('HoldingForm', () => {
  it('shows validation errors and does not submit invalid data', async () => {
    const onSubmit = vi.fn()
    render(<HoldingForm onSubmit={onSubmit} onCancel={() => {}} />)
    await userEvent.click(screen.getByRole('button', { name: /add stock/i }))
    expect(await screen.findByText(/stock symbol is required/i)).toBeInTheDocument()
    expect(screen.getByText(/quantity must be greater than 0/i)).toBeInTheDocument()
    expect(onSubmit).not.toHaveBeenCalled()
  })
  it('submits normalised data when valid', async () => {
    const onSubmit = vi.fn().mockResolvedValue()
    render(<HoldingForm onSubmit={onSubmit} onCancel={() => {}} />)
    await userEvent.type(screen.getByLabelText(/stock symbol/i), 'reliance')
    await userEvent.type(screen.getByLabelText(/quantity/i), '10')
    await userEvent.type(screen.getByLabelText(/average buying price/i), '2500.5')
    await userEvent.type(screen.getByLabelText(/purchase date/i), '2024-01-15')
    await userEvent.click(screen.getByRole('button', { name: /add stock/i }))
    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1))
    expect(onSubmit.mock.calls[0][0]).toMatchObject({ symbol: 'RELIANCE', quantity: 10, avgBuyPrice: 2500.5, purchaseDate: '2024-01-15' })
  })
  it('shows a server error', async () => {
    const onSubmit = vi.fn().mockRejectedValue({ response: { data: { message: 'Boom from server' } } })
    render(<HoldingForm onSubmit={onSubmit} onCancel={() => {}} />)
    await userEvent.type(screen.getByLabelText(/stock symbol/i), 'TCS')
    await userEvent.type(screen.getByLabelText(/quantity/i), '1')
    await userEvent.type(screen.getByLabelText(/average buying price/i), '1')
    await userEvent.type(screen.getByLabelText(/purchase date/i), '2024-01-15')
    await userEvent.click(screen.getByRole('button', { name: /add stock/i }))
    expect(await screen.findByText(/boom from server/i)).toBeInTheDocument()
  })
})

describe('Login page', () => {
  const renderLogin = (mode = 'login') => render(<MemoryRouter><AuthProvider><Login mode={mode} /></AuthProvider></MemoryRouter>)
  it('validates before calling the API', async () => {
    renderLogin()
    await userEvent.click(screen.getByRole('button', { name: /sign in/i }))
    expect(await screen.findByText(/enter a valid email/i)).toBeInTheDocument()
    expect(screen.getByText(/password is required/i)).toBeInTheDocument()
  })
  it('register mode asks for name and enforces password length', async () => {
    renderLogin('register')
    await userEvent.type(screen.getByLabelText(/email/i), 'a@b.co')
    await userEvent.type(screen.getByLabelText(/password/i), 'short')
    await userEvent.click(screen.getByRole('button', { name: /create account/i }))
    expect(await screen.findByText(/8-72 characters/i)).toBeInTheDocument()
    expect(screen.getByText(/full name is required/i)).toBeInTheDocument()
  })
})

describe('ProtectedRoute', () => {
  const setup = (value) => {
    vi.spyOn(authCtx, 'useAuth').mockReturnValue(value)
    return render(
      <MemoryRouter initialEntries={['/secret']}>
        <Routes>
          <Route path="/login" element={<p>login page</p>} />
          <Route path="/secret" element={<ProtectedRoute><p>secret data</p></ProtectedRoute>} />
        </Routes>
      </MemoryRouter>,
    )
  }
  it('redirects anonymous users to login', () => { setup({ user: null, loading: false }); expect(screen.getByText('login page')).toBeInTheDocument() })
  it('renders for authenticated users', () => { setup({ user: { id: 1 }, loading: false }); expect(screen.getByText('secret data')).toBeInTheDocument() })
})

describe('UI pieces', () => {
  it('StatCard renders value and sub text', () => {
    render(<StatCard label="Total" value="₹100" sub="note" />)
    expect(screen.getByText('₹100')).toBeInTheDocument()
    expect(screen.getByText('note')).toBeInTheDocument()
  })
  it('RiskGauge is accessible and honest when there is no score', () => {
    const { rerender } = render(<RiskGauge score={72} category="High Risk" />)
    expect(screen.getByRole('img', { name: /72 out of 100, High Risk/i })).toBeInTheDocument()
    rerender(<RiskGauge score={null} />)
    expect(screen.getByRole('img', { name: /no risk score/i })).toBeInTheDocument()
  })
})
