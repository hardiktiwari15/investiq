import { Bar, BarChart, CartesianGrid, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import useFetch from '../hooks/useFetch'
import { AnalyticsApi } from '../services/api'
import { Badge, Card, Empty, ErrorBox, Notice, Spinner, StatCard, chartColors, chartTooltip, riskColor } from '../components/ui'
import RiskGauge from '../components/RiskGauge'
import { dateTime, num, shortSymbol } from '../utils/format'

const levelColor = (l) => (l === 'Low' ? 'green' : l === 'High' ? 'red' : l === 'Moderate' ? 'amber' : 'slate')

export default function RiskAnalysis() {
  const { data: r, loading, error, reload } = useFetch(AnalyticsApi.risk, [])
  if (loading) return <Spinner label="Analysing risk…" />
  if (error) return <ErrorBox message={error} onRetry={reload} />
  if (r.score == null) return <div className="space-y-4"><h1 className="text-2xl font-bold">Risk Analysis</h1><Card><Empty>Add holdings to see your risk analysis.</Empty></Card></div>
  const sectorData = Object.entries(r.sectorExposurePct).map(([name, value]) => ({ name, value }))
  return (
    <div className="space-y-6">
      <div><h1 className="text-2xl font-bold">Risk Analysis</h1><p className="text-xs text-slate-400">Based on 1 year of delayed daily prices · computed {dateTime(r.asOf)}</p></div>
      {r.dataNotes.map((n) => <Notice key={n} kind="warn">{n}</Notice>)}
      <div className="grid gap-6 lg:grid-cols-3">
        <Card title="Overall portfolio risk" action={<Badge color={riskColor(r.category)}>{r.category}</Badge>}><RiskGauge score={r.score} category={null} /></Card>
        <div className="grid grid-cols-2 content-start gap-3 lg:col-span-2">
          <StatCard label="Diversification score" value={`${num(r.diversificationScore, 0)}/100`} sub="100 = well diversified" />
          <StatCard label="Volatility (annual)" value={r.portfolioVolatilityPct == null ? '—' : `${r.portfolioVolatilityPct}%`} />
          <StatCard label="Max drawdown (1y)" value={r.portfolioMaxDrawdownPct == null ? '—' : `${r.portfolioMaxDrawdownPct}%`} />
          <StatCard label="Beta vs NIFTY 50" value={r.portfolioBeta == null ? '—' : num(r.portfolioBeta)} sub={r.portfolioBeta == null ? 'Needs benchmark data' : '1.0 = moves with the market'} />
        </div>
      </div>
      <Card title="Why this score?">
        <div className="space-y-4">
          {r.components.map((c) => (
            <div key={c.name}>
              <div className="mb-1 flex flex-wrap items-center justify-between gap-2 text-sm"><span className="font-medium">{c.name} <span className="text-xs text-slate-400">· weight {Math.round(c.weight * 100)}%</span></span><span>{c.rawLabel} → <b>{Math.round(c.score)}</b>/100</span></div>
              <div className="h-2 overflow-hidden rounded-full bg-navy-900"><div className="h-full rounded-full" style={{ width: `${c.score}%`, background: c.score < 35 ? '#22c55e' : c.score < 65 ? '#f59e0b' : '#ef4444' }} /></div>
              <p className="mt-1 text-xs text-slate-400">{c.explanation}</p>
            </div>
          ))}
          <ul className="list-disc space-y-1 pl-5 text-xs text-slate-400">{r.explanation.slice(r.components.length + 1).map((e) => <li key={e}>{e}</li>)}</ul>
        </div>
      </Card>
      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Sector exposure">
          <div className="h-64" role="img" aria-label="Sector exposure"><ResponsiveContainer><BarChart data={sectorData} layout="vertical" margin={{ left: 10 }}>
            <CartesianGrid stroke="#1f2b45" strokeDasharray="3 3" horizontal={false} /><XAxis type="number" unit="%" tick={{ fill: '#94a3b8', fontSize: 11 }} />
            <YAxis type="category" dataKey="name" width={90} tick={{ fill: '#94a3b8', fontSize: 11 }} /><Tooltip {...chartTooltip} formatter={(v) => `${v}%`} />
            <Bar dataKey="value" radius={4}>{sectorData.map((_, i) => <Cell key={i} fill={chartColors[i % chartColors.length]} />)}</Bar></BarChart></ResponsiveContainer></div>
        </Card>
        <Card title="Risk contribution by stock">
          <div className="h-64" role="img" aria-label="Risk contribution"><ResponsiveContainer><BarChart data={r.stocks.filter((s) => s.riskContributionPct != null).map((s) => ({ name: shortSymbol(s.symbol), value: s.riskContributionPct }))}>
            <CartesianGrid stroke="#1f2b45" strokeDasharray="3 3" /><XAxis dataKey="name" tick={{ fill: '#94a3b8', fontSize: 11 }} /><YAxis unit="%" tick={{ fill: '#94a3b8', fontSize: 11 }} />
            <Tooltip {...chartTooltip} formatter={(v) => `${v}%`} /><Bar dataKey="value" fill="#7c6cff" radius={4} /></BarChart></ResponsiveContainer></div>
          <p className="mt-2 text-xs text-slate-400">Share of total portfolio variance attributable to each stock.</p>
        </Card>
      </div>
      <Card title="Individual stock risk">
        <div className="overflow-x-auto"><table className="min-w-full"><thead className="border-b border-navy-600/60"><tr>{['Stock', 'Sector', 'Weight', 'Volatility', 'Max drawdown', 'Beta', 'Risk level', 'Risk contribution'].map((h) => <th key={h} className="th">{h}</th>)}</tr></thead>
          <tbody className="divide-y divide-navy-600/40">{r.stocks.map((s) => (
            <tr key={s.symbol}><td className="td font-medium">{shortSymbol(s.symbol)}</td><td className="td">{s.sector}</td><td className="td">{s.weightPct}%</td>
              <td className="td">{s.volatilityPct ?? '—'}{s.volatilityPct != null && '%'}</td><td className="td">{s.maxDrawdownPct ?? '—'}{s.maxDrawdownPct != null && '%'}</td>
              <td className="td">{s.beta ?? '—'}</td><td className="td"><Badge color={levelColor(s.level)}>{s.level}</Badge></td><td className="td">{s.riskContributionPct ?? '—'}{s.riskContributionPct != null && '%'}</td></tr>))}</tbody></table></div>
      </Card>
      <p className="text-xs text-slate-500">Methodology: see docs/RISK_METHODOLOGY.md. Risk figures describe past price behaviour and are not a prediction.</p>
    </div>
  )
}
