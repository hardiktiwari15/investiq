/** Semi-circle risk meter, score 0-100 (higher = riskier). */
export default function RiskGauge({ score, category }) {
  const s = score ?? 0
  const angle = Math.PI * (1 - s / 100)
  const cx = 100, cy = 100, r = 80
  const x = cx + r * Math.cos(angle), y = cy - r * Math.sin(angle)
  const color = s < 35 ? '#0E8F5E' : s < 65 ? '#F5A524' : '#D23B3B'
  return (
    <div className="flex flex-col items-center" role="img" aria-label={score == null ? 'No risk score yet' : `Risk score ${score} out of 100, ${category}`}>
      <svg viewBox="0 0 200 115" className="w-full max-w-[260px]">
        <path d="M20 100 A80 80 0 0 1 180 100" fill="none" stroke="#E3E7EC" strokeWidth="14" strokeLinecap="round" />
        {score != null && <path d={`M20 100 A80 80 0 0 1 ${x.toFixed(2)} ${y.toFixed(2)}`} fill="none" stroke={color} strokeWidth="14" strokeLinecap="round" />}
        <text x="100" y="92" textAnchor="middle" fontSize="30" fontWeight="700" fill="#101828">{score ?? '—'}</text>
        <text x="100" y="110" textAnchor="middle" fontSize="10" fill="#6B7585">{score == null ? 'Add holdings' : 'out of 100'}</text>
      </svg>
      {category && <span className="mt-1 text-sm font-semibold" style={{ color }}>{category}</span>}
    </div>
  )
}
