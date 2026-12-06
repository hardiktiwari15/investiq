import { useState } from 'react'
import { Bar, BarChart, CartesianGrid, Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { Search } from 'lucide-react'
import useFetch from '../hooks/useFetch'
import { AnalyticsApi } from '../services/api'
import { Badge, Card, Empty, ErrorBox, Notice, Spinner, chartTooltip, sentimentColor } from '../components/ui'
import { dateTime } from '../utils/format'

const sentColors = { Positive: '#22c55e', Neutral: '#64748b', Negative: '#ef4444' }

export default function MarketSentiment() {
  const [input, setInput] = useState('')
  const [query, setQuery] = useState({ scope: 'portfolio', q: '' })
  const { data, loading, error, reload } = useFetch(() => AnalyticsApi.sentiment(query.q ? { q: query.q } : { scope: query.scope }), [query])
  const outlook = useFetch(AnalyticsApi.outlook, [])

  const dist = data ? Object.entries(data.distribution).map(([name, value]) => ({ name, value })) : []
  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">Market Sentiment</h1>
      <Card>
        <form className="flex flex-wrap gap-2" onSubmit={(e) => { e.preventDefault(); setQuery({ scope: 'portfolio', q: input.trim() }) }}>
          <div className="relative min-w-[200px] flex-1"><Search size={16} className="absolute left-3 top-2.5 text-slate-500" />
            <input aria-label="Company or symbol" className="input pl-9" placeholder="Filter by company or symbol, e.g. Reliance" value={input} onChange={(e) => setInput(e.target.value)} /></div>
          <button className="btn-primary" type="submit">Search</button>
          <button type="button" className="btn-ghost" onClick={() => { setInput(''); setQuery({ scope: 'portfolio', q: '' }) }}>My holdings</button>
          <button type="button" className="btn-ghost" onClick={() => { setInput(''); setQuery({ scope: 'market', q: '' }) }}>Overall market</button>
        </form>
      </Card>
      {loading && <Spinner />}
      <ErrorBox message={error} onRetry={reload} />
      {data && (<>
        {data.warning && <Notice kind="warn">{data.warning}</Notice>}
        <p className="text-xs text-slate-400">Method: {data.method}. {data.lastUpdated ? `Last fetched ${dateTime(data.lastUpdated)}.` : ''} Classifications are automated and can be wrong.</p>
        {data.articles.length === 0 ? <Card><Empty>No articles to show.</Empty></Card> : (
          <>
            <div className="grid gap-6 lg:grid-cols-3">
              <Card title="Sentiment distribution">
                <div className="h-56" role="img" aria-label="Sentiment distribution"><ResponsiveContainer><PieChart><Pie data={dist} dataKey="value" nameKey="name" innerRadius={40} outerRadius={75}>{dist.map((d) => <Cell key={d.name} fill={sentColors[d.name]} stroke="none" />)}</Pie><Tooltip {...chartTooltip} /><Legend /></PieChart></ResponsiveContainer></div>
                <p className="text-center text-xs text-slate-400">Average score {data.avgScore} · Trend: <b>{data.trend}</b></p>
              </Card>
              <Card title="Sentiment history" className="lg:col-span-2">
                <div className="h-56" role="img" aria-label="Sentiment history by day"><ResponsiveContainer><BarChart data={data.history}><CartesianGrid stroke="#1f2b45" strokeDasharray="3 3" />
                  <XAxis dataKey="date" tick={{ fill: '#94a3b8', fontSize: 11 }} tickFormatter={(d) => d.slice(5)} /><YAxis allowDecimals={false} tick={{ fill: '#94a3b8', fontSize: 11 }} /><Tooltip {...chartTooltip} /><Legend />
                  <Bar dataKey="positive" name="Positive" stackId="a" fill={sentColors.Positive} /><Bar dataKey="neutral" name="Neutral" stackId="a" fill={sentColors.Neutral} /><Bar dataKey="negative" name="Negative" stackId="a" fill={sentColors.Negative} /></BarChart></ResponsiveContainer></div>
              </Card>
            </div>
            <Card title="Latest headlines"><ul className="divide-y divide-navy-600/60">{data.articles.map((n) => (
              <li key={n.id} className="flex items-start gap-3 py-3"><Badge color={sentimentColor(n.sentiment)}>{n.sentiment}</Badge>
                <div className="min-w-0"><a href={n.url} target="_blank" rel="noopener noreferrer" className="text-sm font-medium hover:text-accent">{n.title}</a>
                  <p className="text-xs text-slate-400">{n.source} · {dateTime(n.publishedAt)} · score {n.sentimentScore}</p></div></li>))}</ul></Card>
          </>)}
      </>)}

      <h2 className="pt-4 text-xl font-bold">Market outlook <span className="text-sm font-normal text-slate-400">(estimates, not predictions)</span></h2>
      {outlook.loading && <Spinner />}
      <ErrorBox message={outlook.error} onRetry={outlook.reload} />
      {outlook.data && (<>
        <Notice kind="warn">{outlook.data.disclaimer}</Notice>
        {outlook.data.scenarios.length === 0 ? <Card><Empty>{outlook.data.signals[0]}</Empty></Card> : (
          <div className="grid gap-4 md:grid-cols-3">{outlook.data.scenarios.map((s) => {
            const c = s.name === 'Bullish' ? 'text-gain' : s.name === 'Bearish' ? 'text-loss' : 'text-slate-200'
            return <Card key={s.name} title={`${s.name} scenario`}><p className={`text-3xl font-bold ${c}`}>{s.weightPct}%</p><p className="text-xs text-slate-400">heuristic weight</p>
              <ul className="mt-3 list-disc space-y-1 pl-5 text-xs text-slate-300">{s.factors.map((f) => <li key={f}>{f}</li>)}</ul></Card>
          })}</div>)}
        {outlook.data.dataNotes.map((n) => <p key={n} className="text-xs text-slate-500">{n}</p>)}
        <p className="text-xs text-slate-500">Method: {outlook.data.method}. See docs/OUTLOOK_METHODOLOGY.md.</p>
      </>)}
    </div>
  )
}
