import { useMemo } from 'react'
import { Activity, Award, CheckCircle2, Gauge, Lightbulb, OctagonAlert, TrendingUp, Zap } from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import { useDataStore } from '@/store/dataStore'
import { avg, fmtNum, getScoreColor } from '@/utils/format'
import { LineChart, Line, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts'

export default function DriverPerformance() {
  const user = useAuthStore(s => s.user)
  const { getDriverTrips } = useDataStore()
  const trips = useMemo(() => getDriverTrips(user?.id || ''), [user, getDriverTrips])

  const stats = useMemo(() => ({
    avgScore: avg(trips.map(t => t.driver_score)),
    harshBraking: trips.reduce((a, t) => a + t.harsh_braking_count, 0),
    suddenAccel: trips.reduce((a, t) => a + t.sudden_acceleration_count, 0),
    overspeed: trips.reduce((a, t) => a + t.overspeed_count, 0),
  }), [trips])

  const scoreColor = getScoreColor(stats.avgScore)
  const r = 52; const circ = 2 * Math.PI * r
  const strokeOffset = circ * (1 - stats.avgScore / 100)

  const trendData = useMemo(() =>
    trips.slice(0, 20).reverse().map((t, i) => ({ trip: i + 1, score: t.driver_score, speed: t.speed_kmph }))
  , [trips])

  const tips = useMemo(() => {
    const t: { Icon: React.ElementType; color: string; tip: string }[] = []
    const avg_harsh = stats.harshBraking / Math.max(trips.length, 1)
    const avg_over = stats.overspeed / Math.max(trips.length, 1)
    if (avg_harsh > 3) t.push({ Icon: OctagonAlert, color: '#D93829', tip: 'Maintain longer following distance to reduce harsh braking events and improve your eco score.' })
    if (stats.suddenAccel > 10) t.push({ Icon: Gauge, color: '#D98A1A', tip: 'Accelerate smoothly — sudden bursts drain the battery faster and lower your score.' })
    if (avg_over > 2) t.push({ Icon: Zap, color: '#4D6CFA', tip: 'Staying within speed limits improves range by up to 25% and keeps your score high.' })
    if (stats.avgScore >= 80) t.push({ Icon: Award, color: '#4F9A31', tip: 'Excellent eco driving! Keep this standard to maximize battery range.' })
    if (!t.length) t.push({ Icon: CheckCircle2, color: '#4F9A31', tip: 'Your driving behaviour is within acceptable parameters. Keep it up!' })
    return t
  }, [stats, trips])

  if (!trips.length) {
    return (
      <div className="page">
        <div className="page-body" style={{ color: 'var(--muted)' }}>No performance data found.</div>
      </div>
    )
  }

  return (
    <div className="page fade-up">
      <div className="topbar">
        <div className="topbar-title"><Activity size={20} color="#7C5CFA" /> My Performance</div>
      </div>

      <div className="page-body">
        <div className="grid-2" style={{ marginBottom: '1.5rem' }}>
          <div className="card" style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: '.75rem', padding: '1.8rem' }}>
            <div className="sec-head" style={{ width: '100%', marginBottom: 0 }}>
              <h3><Award size={17} color="#D98A1A" /> Eco Score</h3>
            </div>
            <svg width="160" height="160" viewBox="0 0 160 160">
              <circle cx="80" cy="80" r={r} fill="none" stroke="#EAE2D0" strokeWidth="12" />
              <circle cx="80" cy="80" r={r} fill="none" stroke={scoreColor} strokeWidth="12"
                strokeDasharray={circ} strokeDashoffset={strokeOffset} strokeLinecap="round"
                style={{ transform: 'rotate(-90deg)', transformOrigin: '80px 80px', transition: 'stroke-dashoffset 1.2s ease' }} />
              <text x="80" y="86" textAnchor="middle" fill={scoreColor} fontSize="28" fontWeight="800" fontFamily="Fraunces">{Math.round(stats.avgScore)}</text>
              <text x="80" y="102" textAnchor="middle" fill="#646874" fontSize="12">/ 100</text>
            </svg>
            <span className={`badge ${stats.avgScore >= 75 ? 'badge-success' : stats.avgScore >= 50 ? 'badge-warning' : 'badge-danger'}`} style={{ fontSize: '.85rem', padding: '.3rem 1rem' }}>
              {stats.avgScore >= 75 ? 'Excellent' : stats.avgScore >= 50 ? 'Average' : 'Needs Improvement'}
            </span>
            <div style={{ width: '100%', marginTop: '.5rem' }}>
              {[
                ['Harsh Braking Events', stats.harshBraking, 50],
                ['Sudden Acceleration', stats.suddenAccel, 50],
                ['Overspeed Events', stats.overspeed, 20],
              ].map(([l, v, max]) => (
                <div key={String(l)} style={{ marginBottom: '.75rem' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '.78rem', marginBottom: '.3rem' }}>
                    <span style={{ color: 'var(--muted)', fontWeight: 600 }}>{l}</span>
                    <span style={{ color: Number(v) > Number(max) / 2 ? 'var(--danger)' : 'var(--success)', fontWeight: 700 }}>{v}</span>
                  </div>
                  <div className="prog-track"><div className={`prog-fill ${Number(v) < Number(max) / 3 ? 'prog-green' : Number(v) < Number(max) * 2 / 3 ? 'prog-amber' : 'prog-red'}`} style={{ width: `${Math.min((Number(v) / Number(max)) * 100, 100)}%` }} /></div>
                </div>
              ))}
            </div>
          </div>

          <div className="card">
            <div className="sec-head"><h3><Lightbulb size={17} color="#D98A1A" /> Improvement Tips</h3></div>
            {tips.map(({ Icon, color, tip }, i) => (
              <div key={i} style={{ display: 'flex', alignItems: 'flex-start', gap: '.8rem', padding: '.9rem', background: 'var(--surface-2)', borderRadius: 12, marginBottom: '.65rem' }}>
                <Icon size={18} color={color} style={{ flexShrink: 0, marginTop: 2 }} />
                <p style={{ fontSize: '.86rem', color: 'var(--muted)', lineHeight: 1.6 }}>{tip}</p>
              </div>
            ))}
          </div>
        </div>

        <div className="card" style={{ marginBottom: '1.5rem' }}>
          <div className="sec-head"><h3><TrendingUp size={17} color="#D34A08" /> Score Trend (Last 20 Trips)</h3></div>
          <ResponsiveContainer width="100%" height={260}>
            <LineChart data={trendData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#EAE2D0" />
              <XAxis dataKey="trip" stroke="#646874" fontSize={11} label={{ value: 'Trip', position: 'bottom', fill: '#646874', fontSize: 11 }} />
              <YAxis stroke="#646874" fontSize={11} domain={[0, 100]} />
              <Tooltip contentStyle={{ background: '#FFFFFF', border: '1px solid #E8DFCE', borderRadius: 10, color: '#1A1B25' }} />
              <Line type="monotone" dataKey="score" stroke="#D34A08" strokeWidth={2.5} dot={{ fill: '#D34A08', r: 4 }} name="Eco Score" />
            </LineChart>
          </ResponsiveContainer>
        </div>

        <div className="card">
          <div className="sec-head"><h3>Trip Behaviour History</h3></div>
          <div className="tbl-wrap">
            <table>
              <thead><tr><th>#</th><th>Route</th><th>Score</th><th>Harsh Braking</th><th>Sudden Accel</th><th>Overspeed</th><th>Speed</th></tr></thead>
              <tbody>
                {trips.slice(0, 20).map((t, i) => (
                  <tr key={i}>
                    <td style={{ color: 'var(--muted)' }}>{i + 1}</td>
                    <td>{t.start_location} → {t.destination}</td>
                    <td><span style={{ color: getScoreColor(t.driver_score), fontWeight: 700 }}>{fmtNum(t.driver_score)}</span></td>
                    <td>{t.harsh_braking_count}</td>
                    <td>{t.sudden_acceleration_count}</td>
                    <td>{t.overspeed_count}</td>
                    <td>{fmtNum(t.speed_kmph)} km/h</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  )
}
