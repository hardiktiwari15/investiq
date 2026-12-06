import { Link } from 'react-router-dom'
import { Area, AreaChart, Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { Briefcase, IndianRupee, Layers, Percent, ShieldAlert, TrendingUp } from 'lucide-react'
import useFetch from '../hooks/useFetch'
import { AnalyticsApi } from '../services/api'
import { Badge, Card, DataStamp, Empty, ErrorBox, Notice, Spinner, StatCard, chartColors, chartTooltip, riskColor, sentimentColor } from '../components/ui'
import RiskGauge from '../components/RiskGauge'
import { dateTime, inr, pct, shortSymbol, tone } from '../utils/format'

export default function Overview() {
  const { data, loading, error, reload } = useFetch(AnalyticsApi.dashboard, [])
  if (loading) return <Spinner label="Building your dashboard…" />
  if (error) return <ErrorBox message={error} onRetry={reload} />
  const { summary: s, risk, topPerformers, worstPerformers, allocation, sectors, performance, sentiment, activeAlerts, warnings } = data

  if (s.stockCount === 0)
    return (
      <div className="space-y-4">
        <h1 className="text-2xl font-bold">Overview</h1>
        <Card><Empty>Your portfolio is empty. <Link to="/portfolio" className="text-accent underline">Add your first stock</Link> or import a CSV to see your dashboard.</Empty></Card>
      </div>
    )

  const returns = s.holdings.filter((h) => h.returnPct !== null).map((h) => ({ name: shortSymbol(h.symbol), value: Number(h.returnPct) }))
  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-2">
        <div>
          <h1 className="text-2xl font-bold">Overview</h1>
          <p className="text-xs text-slate-400">Prices: delayed{s.pricesAsOf ? ` · oldest price as of ${dateTime(s.pricesAsOf)}` : ''}</p>
        </div>
      </div>
      {warnings?.map((w) => <Notice key={w} kind="warn">{w}</Notice>)}

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-3 xl:grid-cols-6">
        <StatCard label="Total investment" value={inr(s.totalInvestment, 0)} icon={IndianRupee} />
        <StatCard label="Current value" value={inr(s.currentValue, 0)} icon={Briefcase} sub={s.unpricedCount ? `${s.unpricedCount} unpriced` : undefined} />
        <StatCard label="Profit / loss" value={inr(s.profitLoss, 0)} valueClass={tone(s.profitLoss)} icon={TrendingUp} />
        <StatCard label="Overall return" value={pct(s.returnPct)} valueClass={tone(s.returnPct)} icon={Percent} />
        <StatCard label="Risk score" value={risk?.score ?? '—'} sub={risk?.category} icon={ShieldAlert} />
        <StatCard label="Stocks held" value={s.stockCount} icon={Layers} />
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <Card title="Portfolio performance (current holdings, last 6 months)" className="lg:col-span-2">
          {performance.length < 2 ? <Empty>Not enough price history yet.</Empty> : (
            <div className="h-64" role="img" aria-label="Portfolio value over time">
              <ResponsiveContainer>
                <AreaChart data={performance}>
                  <defs>
                    <linearGradient id="pv" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#7c6cff" stopOpacity={0.5} /><stop offset="100%" stopColor="#7c6cff" stopOpacity={0} /></linearGradient>
                  </defs>
                  <CartesianGrid stroke="#1f2b45" strokeDasharray="3 3" />
                  <XAxis dataKey="date" tick={{ fill: '#94a3b8', fontSize: 11 }} tickFormatter={(d) => d.slice(5)} minTickGap={30} />
                  <YAxis tick={{ fill: '#94a3b8', fontSize: 11 }} width={70} tickFormatter={(v) => `${(v / 1000).toFixed(0)}k`} domain={['auto', 'auto']} />
                  <Tooltip {...chartTooltip} formatter={(v) => inr(v)} />
                  <Area type="monotone" dataKey="value" name="Value" stroke="#7c6cff" fill="url(#pv)" strokeWidth={2} />
                  <Area type="stepAfter" dataKey="invested" name="Invested" stroke="#3b82f6" fill="none" strokeDasharray="4 4" />
                  <Legend />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>
        <Card title="Risk meter" action={risk?.category && <Badge color={riskColor(risk.category)}>{risk.category}</Badge>}>
          <RiskGauge score={risk?.score} category={null} />
          <Link to="/risk" className="mt-3 block text-center text-xs text-accent underline">See how this score is calculated</Link>
        </Card>
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <PieCard title="Investment allocation" data={allocation} />
        <PieCard title="Sector distribution" data={sectors} />
        <Card title="Individual stock returns">
          <div className="h-64" role="img" aria-label="Return by stock">
            <ResponsiveContainer>
              <BarChart data={returns} layout="vertical" margin={{ left: 10 }}>
                <CartesianGrid stroke="#1f2b45" strokeDasharray="3 3" horizontal={false} />
                <XAxis type="number" tick={{ fill: '#94a3b8', fontSize: 11 }} unit="%" />
                <YAxis type="category" dataKey="name" tick={{ fill: '#94a3b8', fontSize: 11 }} width={70} />
                <Tooltip {...chartTooltip} formatter={(v) => `${v.toFixed(2)}%`} />
                <Bar dataKey="value" radius={4}>{returns.map((r, i) => <Cell key={i} fill={r.value >= 0 ? '#22c55e' : '#ef4444'} />)}</Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Top performing stocks"><HoldingList items={topPerformers} /></Card>
        <Card title="Worst performing stocks"><HoldingList items={worstPerformers} /></Card>
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <Card title="Market sentiment summary">
          {!sentiment || sentiment.articles.length === 0 ? <Empty>{sentiment?.warning || 'No news available.'}</Empty> : (
            <div className="space-y-2 text-sm">
              {Object.entries(sentiment.distribution).map(([k, v]) => (
                <div key={k} className="flex items-center justify-between"><Badge color={sentimentColor(k)}>{k}</Badge><span>{v}</span></div>
              ))}
              <p className="pt-2 text-xs text-slate-400">Trend: {sentiment.trend} · avg score {sentiment.avgScore}</p>
            </div>
          )}
        </Card>
        <Card title="Recent market news" className="lg:col-span-2">
          {!sentiment || sentiment.articles.length === 0 ? <Empty>{sentiment?.warning || 'No news available.'}</Empty> : (
            <ul className="divide-y divide-navy-600/60">
              {sentiment.articles.slice(0, 5).map((n) => (
                <li key={n.id} className="flex items-start gap-3 py-2">
                  <Badge color={sentimentColor(n.sentiment)}>{n.sentiment}</Badge>
                  <div className="min-w-0">
                    <a href={n.url} target="_blank" rel="noopener noreferrer" className="block truncate text-sm hover:text-accent">{n.title}</a>
                    <p className="text-xs text-slate-400">{n.source} · {dateTime(n.publishedAt)}</p>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Card>
      </div>

      <Card title="Active price alerts" action={<Link to="/alerts" className="text-xs text-accent underline">Manage</Link>}>
        {activeAlerts.length === 0 ? <Empty>No active alerts.</Empty> : (
          <ul className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
            {activeAlerts.map((a) => <li key={a.id} className="rounded-lg bg-navy-900 px-3 py-2 text-sm">{shortSymbol(a.symbol)} {a.direction === 'ABOVE' ? '≥' : '≤'} {inr(a.targetPrice)}</li>)}
          </ul>
        )}
      </Card>
    </div>
  )
}

function PieCard({ title, data }) {
  return (
    <Card title={title}>
      <div className="h-64" role="img" aria-label={title}>
        <ResponsiveContainer>
          <PieChart>
            <Pie data={data} dataKey="value" nameKey="name" innerRadius={45} outerRadius={80} paddingAngle={2}>
              {data.map((_, i) => <Cell key={i} fill={chartColors[i % chartColors.length]} stroke="none" />)}
            </Pie>
            <Tooltip {...chartTooltip} formatter={(v, n, p) => [`${inr(v, 0)} (${p.payload.pct}%)`, shortSymbol(n)]} />
            <Legend formatter={(v) => <span className="text-xs text-slate-300">{shortSymbol(v)}</span>} />
          </PieChart>
        </ResponsiveContainer>
      </div>
    </Card>
  )
}

function HoldingList({ items }) {
  if (!items.length) return <Empty>No priced holdings yet.</Empty>
  return (
    <ul className="divide-y divide-navy-600/60">
      {items.map((h) => (
        <li key={h.id} className="flex items-center justify-between py-2 text-sm">
          <div><p className="font-medium">{shortSymbol(h.symbol)}</p><p className="text-xs text-slate-400">{h.companyName}</p></div>
          <div className="text-right"><p className={tone(h.returnPct)}>{pct(h.returnPct)}</p><p className={`text-xs ${tone(h.profitLoss)}`}>{inr(h.profitLoss, 0)}</p></div>
        </li>
      ))}
    </ul>
  )
}
