import { useMemo, useState } from 'react'
import { Calendar, MapPin, Route, Wallet, Zap } from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import { useDataStore } from '@/store/dataStore'
import { fmtRs, fmtNum, sum, avg } from '@/utils/format'
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts'

export default function DriverTrips() {
  const user = useAuthStore(s => s.user)
  const { getDriverTrips } = useDataStore()
  const trips = useMemo(() => getDriverTrips(user?.id || ''), [user, getDriverTrips])
  const [search, setSearch] = useState('')

  const filtered = useMemo(() =>
    trips.filter(t => !search || t.start_location.toLowerCase().includes(search.toLowerCase()) || t.destination.toLowerCase().includes(search.toLowerCase()))
  , [trips, search])

  const monthlyData = useMemo(() => {
    const months = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December']
    return months.map(m => {
      const mt = trips.filter(t => t.month === m)
      return { month: m.slice(0, 3), dist: sum(mt.map(t => t.distance_travelled_km)), cost: sum(mt.map(t => t.total_trip_cost)) }
    }).filter(d => d.dist > 0)
  }, [trips])

  const kpis = useMemo(() => ({
    totalDist: sum(trips.map(t => t.distance_travelled_km)),
    totalCost: sum(trips.map(t => t.total_trip_cost)),
    totalTrips: trips.length,
    avgEnergy: avg(trips.map(t => t.energy_consumed_kwh)),
  }), [trips])

  return (
    <div className="page fade-up">
      <div className="topbar">
        <div className="topbar-title"><Route size={20} color="#4D6CFA" /> My Trips</div>
      </div>

      <div className="page-body">
        <div className="kpi-grid cols-4">
          {[
            { Icon: Route,  bg: '#ECF0FF', color: '#4D6CFA', val: String(kpis.totalTrips),            lbl: 'Total Trips' },
            { Icon: MapPin, bg: '#EBF5E6', color: '#4F9A31', val: fmtNum(kpis.totalDist) + ' km',     lbl: 'Total Distance' },
            { Icon: Wallet, bg: '#FDEEE6', color: '#D34A08', val: fmtRs(kpis.totalCost),              lbl: 'Total Cost' },
            { Icon: Zap,    bg: '#FEF4E2', color: '#D98A1A', val: fmtNum(kpis.avgEnergy) + ' kWh',    lbl: 'Avg Energy / Trip' },
          ].map(({ Icon, bg, color, val, lbl }) => (
            <div key={lbl} className="kpi-card">
              <div className="kpi-icon" style={{ background: bg, color }}><Icon size={20} strokeWidth={2.1} /></div>
              <div><div className="kpi-val">{val}</div><div className="kpi-lbl">{lbl}</div></div>
            </div>
          ))}
        </div>

        <div className="card" style={{ marginBottom: '1.5rem' }}>
          <div className="sec-head"><h3><Calendar size={17} color="#4D6CFA" /> Monthly Distance &amp; Cost</h3></div>
          <ResponsiveContainer width="100%" height={240}>
            <BarChart data={monthlyData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#EAE2D0" />
              <XAxis dataKey="month" stroke="#646874" fontSize={11} />
              <YAxis stroke="#646874" fontSize={11} />
              <Tooltip contentStyle={{ background: '#FFFFFF', border: '1px solid #E8DFCE', borderRadius: 10, color: '#1A1B25' }} />
              <Bar dataKey="dist" fill="#4D6CFA" name="Distance (km)" radius={[6, 6, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>

        <div style={{ marginBottom: '1rem' }}>
          <input className="input" style={{ maxWidth: 320 }} placeholder="Search trips by location..." value={search} onChange={e => setSearch(e.target.value)} />
        </div>

        <div className="card">
          <div className="tbl-wrap">
            <table>
              <thead><tr><th>Date</th><th>From</th><th>To</th><th>Distance</th><th>Energy</th><th>Cost</th><th>Battery</th><th>Weather</th></tr></thead>
              <tbody>
                {filtered.map((t, i) => (
                  <tr key={i}>
                    <td style={{ fontSize: '.78rem', color: 'var(--muted)' }}>{t.timestamp?.toString().slice(0, 10)}</td>
                    <td>{t.start_location}</td>
                    <td>{t.destination}</td>
                    <td>{fmtNum(t.distance_travelled_km)} km</td>
                    <td>{fmtNum(t.energy_consumed_kwh)} kWh</td>
                    <td>{fmtRs(t.total_trip_cost)}</td>
                    <td><span style={{ color: t.battery_percentage > 50 ? 'var(--success)' : t.battery_percentage > 25 ? 'var(--warning)' : 'var(--danger)', fontWeight: 700 }}>{t.battery_percentage}%</span></td>
                    <td><span className="badge badge-info">{t.weather_condition}</span></td>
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
