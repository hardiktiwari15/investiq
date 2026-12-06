import { Link } from 'react-router-dom'
import { Area, AreaChart, Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { IndianRupee, Layers, Percent, TrendingUp } from 'lucide-react'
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
        <h1>Overview</h1>
        <Card><Empty>Your portfolio is empty. <Link to="/portfolio" className="font-semibold text-accent underline">Add your first stock</Link> or import a CSV to see your dashboard.</Empty></Card>
      </div>
    )

  const returns = s.holdings.filter((h) => h.returnPct !== null).map((h) => ({ name: shortSymbol(h.symbol), value: Number(h.returnPct) }))
  return (
    <div className="space-y-6">
      <section className="grid gap-6 rounded-xl bg-navy-950 p-6 text-white sm:p-8 lg:grid-cols-[1.4fr_1fr] lg:items-end">
        <div>
          <p className="text-sm text-white/60">Portfolio value</p>
          <p className="font-display mt-1 text-5xl font-extrabold tracking-tight sm:text-6xl">{inr(s.currentValue, 0)}</p>
          <p className="mt-3 text-base">
            <span className={`font-semibold ${Number(s.profitLoss) >= 0 ? 'text-[#4ADE9F]' : 'text-[#FF8A8A]'}`}>{Number(s.profitLoss) >= 0 ? 'Up' : 'Down'} {inr(Math.abs(Number(s.profitLoss)), 0)} ({pct(s.returnPct)})</span>
            <span className="text-white/60"> on {inr(s.totalInvestment, 0)} invested</span>
          </p>
          <p className="mt-1 text-xs text-white/45">Prices are delayed{s.pricesAsOf ? `, oldest as of ${dateTime(s.pricesAsOf)}` : ''}{s.unpricedCount ? ` · ${s.unpricedCount} stock(s) have no price` : ''}</p>
        </div>
        <Link to="/risk" className="block rounded-lg bg-white/[0.07] p-4 transition-colors hover:bg-white/10" aria-label={`Risk score ${risk?.score ?? 'unavailable'}. See how it is calculated`}>
          <div className="flex items-baseline justify-between">
            <span className="text-sm text-white/60">Risk score</span>
            <span className="font-display text-3xl font-bold">{risk?.score ?? '—'}<span className="text-base font-medium text-white/50"> / 100</span></span>
          </div>
          <div className="relative mt-3 h-2.5 rounded-full" style={{ background: 'linear-gradient(90deg,#0E8F5E 0%,#F5A524 55%,#D23B3B 100%)' }}>
            {risk?.score != null && <span className="absolute -top-1.5 h-5 w-1.5 -translate-x-1/2 rounded-full bg-white shadow" style={{ left: `${Math.min(100, Math.max(0, risk.score))}%` }} />}
          </div>
          <div className="mt-1.5 flex justify-between text-[11px] text-white/45"><span>Low</span><span>Moderate</span><span>High</span></div>
          <p className="mt-2 text-sm text-white/80">{risk?.category || 'Not enough data'} · see why</p>
        </Link>
      </section>
      {warnings?.map((w) => <Notice key={w} kind="warn">{w}</Notice>)}

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <StatCard label="Total investment" value={inr(s.totalInvestment, 0)} icon={IndianRupee} />
        <StatCard label="Profit or loss" value={inr(s.profitLoss, 0)} valueClass={tone(s.profitLoss)} icon={TrendingUp} />
        <StatCard label="Overall return" value={pct(s.returnPct)} valueClass={tone(s.returnPct)} icon={Percent} />
        <StatCard label="Stocks held" value={s.stockCount} icon={Layers} />
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <Card title="Portfolio performance (current holdings, last 6 months)" className="lg:col-span-2">
          {performance.length < 2 ? <Empty>Not enough price history yet.</Empty> : (
            <div className="h-64" role="img" aria-label="Portfolio value over time">
              <ResponsiveContainer>
                <AreaChart data={performance}>
                  <defs>
                    <linearGradient id="pv" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="#0F6E73" stopOpacity={0.5} /><stop offset="100%" stopColor="#0F6E73" stopOpacity={0} /></linearGradient>
                  </defs>
                  <CartesianGrid stroke="#E3E7EC" strokeDasharray="3 3" />
                  <XAxis dataKey="date" tick={{ fill: '#6B7585', fontSize: 11 }} tickFormatter={(d) => d.slice(5)} minTickGap={30} />
                  <YAxis tick={{ fill: '#6B7585', fontSize: 11 }} width={70} tickFormatter={(v) => `${(v / 1000).toFixed(0)}k`} domain={['auto', 'auto']} />
                  <Tooltip {...chartTooltip} formatter={(v) => inr(v)} />
                  <Area type="monotone" dataKey="value" name="Value" stroke="#0F6E73" fill="url(#pv)" strokeWidth={2} />
                  <Area type="stepAfter" dataKey="invested" name="Invested" stroke="#F5A524" fill="none" strokeDasharray="4 4" />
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
                <CartesianGrid stroke="#E3E7EC" strokeDasharray="3 3" horizontal={false} />
                <XAxis type="number" tick={{ fill: '#6B7585', fontSize: 11 }} unit="%" />
                <YAxis type="category" dataKey="name" tick={{ fill: '#6B7585', fontSize: 11 }} width={70} />
                <Tooltip {...chartTooltip} formatter={(v) => `${v.toFixed(2)}%`} />
                <Bar dataKey="value" radius={4}>{returns.map((r, i) => <Cell key={i} fill={r.value >= 0 ? '#0E8F5E' : '#D23B3B'} />)}</Bar>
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
