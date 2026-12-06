import { Navigate, Route, Routes } from 'react-router-dom'
import AppLayout from './layouts/AppLayout'
import ProtectedRoute from './components/ProtectedRoute'
import Login from './pages/Login'
import Overview from './pages/Overview'
import Portfolio from './pages/Portfolio'
import RiskAnalysis from './pages/RiskAnalysis'
import MarketSentiment from './pages/MarketSentiment'
import Scanner from './pages/Scanner'
import Watchlist from './pages/Watchlist'
import Alerts from './pages/Alerts'
import SettingsPage from './pages/SettingsPage'

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login mode="login" />} />
      <Route path="/register" element={<Login mode="register" />} />
      <Route element={<ProtectedRoute><AppLayout /></ProtectedRoute>}>
        <Route index element={<Overview />} />
        <Route path="portfolio" element={<Portfolio />} />
        <Route path="risk" element={<RiskAnalysis />} />
        <Route path="sentiment" element={<MarketSentiment />} />
        <Route path="scanner" element={<Scanner />} />
        <Route path="watchlist" element={<Watchlist />} />
        <Route path="alerts" element={<Alerts />} />
        <Route path="settings" element={<SettingsPage />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
