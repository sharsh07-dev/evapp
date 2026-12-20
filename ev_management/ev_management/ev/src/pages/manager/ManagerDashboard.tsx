import { useMemo } from 'react'
import {
  AlertTriangle,
  BatteryCharging,
  Bell,
  Car,
  CheckCircle2,
  LayoutDashboard,
  PlugZap,
  Route,
  Users,
  Wallet,
  Wrench,
  Zap,
} from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import { useDataStore } from '@/store/dataStore'
import { avg, sum, fmtRs, fmtNum, getBattColor, getScoreColor } from '@/utils/format'
import { AreaChart, Area, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts'

function KpiCard({
  Icon,
  bg,
  color,
  val,
  lbl,
}: {
  Icon: React.ElementType
  bg: string
  color: string
  val: string
  lbl: string
}) {
  return (
    <div className="kpi-card">
      <div className="kpi-icon" style={{ background: bg, color }}>
        <Icon size={20} strokeWidth={2.1} />
      </div>
      <div>
        <div className="kpi-val">{val}</div>
        <div className="kpi-lbl">{lbl}</div>
      </div>
    </div>
  )
}

export default function ManagerDashboard() {
  const user = useAuthStore(s => s.user)
  const { getManagerTrips } = useDataStore()
  const trips = useMemo(() => getManagerTrips(user?.id || ''), [user, getManagerTrips])

  const kpis = useMemo(() => {
    const vids = [...new Set(trips.map(t => t.vehicle_id))]
    const active = trips.filter(t => t.vehicle_status === 'Active').length
    const charging = trips.filter(t => t.charging_status === 'Charging' || t.charging_status === 'Fully Charged').length
    const maint = trips.filter(t => t.vehicle_status === 'Under Maintenance').length
    const avgBatt = avg(trips.map(t => t.battery_percentage))
    const totalCost = sum(trips.map(t => t.daily_energy_cost))
    return { vehicles: vids.length, active, charging, maint, avgBatt, totalCost }
  }, [trips])

  const recentTrips = useMemo(() => trips.slice(0, 15), [trips])

  const alerts = useMemo(() =>
    trips.filter(t => t.battery_alert_flag || t.battery_percentage < 25 || t.battery_health_percent < 85 || t.last_service_days > 200).slice(0, 8),
    [trips])

  const weeklyData = useMemo(() => {
    const days = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']
    return days.map((d, i) => ({
      day: d,
      energy: avg(trips.filter((_, idx) => idx % 7 === i).map(t => t.energy_consumed_kwh)) || 0,
      cost: avg(trips.filter((_, idx) => idx % 7 === i).map(t => t.daily_energy_cost)) || 0,
    }))
  }, [trips])

  const driverPerf = useMemo(() => {
    const map: Record<string, { name: string; score: number[]; dist: number[]; batt: number[] }> = {}
    trips.forEach(t => {
      if (!map[t.driver_id]) map[t.driver_id] = { name: t.driver_id, score: [], dist: [], batt: [] }
      map[t.driver_id].score.push(t.driver_score)
      map[t.driver_id].dist.push(t.distance_travelled_km)
      map[t.driver_id].batt.push(t.battery_percentage)
    })
    return Object.entries(map).slice(0, 10).map(([id, d]) => ({
      id,
      avgScore: avg(d.score),
      totalDist: sum(d.dist),
      avgBatt: avg(d.batt),
    })).sort((a, b) => b.avgScore - a.avgScore)
  }, [trips])

  if (!trips.length) {
    return (
      <div className="page">
        <div className="page-body">
          <p style={{ color: 'var(--muted)' }}>Loading dashboard data...</p>
        </div>
      </div>
    )
  }

  return (
    <div className="page fade-up">
      <div className="topbar">
        <div className="topbar-title">
          <LayoutDashboard size={20} strokeWidth={2.1} color="#4D6CFA" />
          <span>Dashboard Overview</span>
        </div>
        <div className="topbar-right">
          <span style={{ fontSize: '.84rem', color: 'var(--muted)', fontWeight: 600 }}>
            {user?.name} · {trips.length} trips
          </span>
        </div>
      </div>

      <div className="page-body">
        {/* Balanced 3x2 KPI Grid */}
        <div className="kpi-grid">
          <KpiCard Icon={Car}             bg="#ECF0FF" color="#4D6CFA" val={String(kpis.vehicles)}       lbl="Total Vehicles" />
          <KpiCard Icon={CheckCircle2}    bg="#EBF5E6" color="#4F9A31" val={String(kpis.active)}         lbl="Active Trips" />
          <KpiCard Icon={PlugZap}         bg="#F0ECFF" color="#7C5CFA" val={String(kpis.charging)}       lbl="Charging / Ready" />
          <KpiCard Icon={Wrench}          bg="#FDECEC" color="#D93829" val={String(kpis.maint)}          lbl="In Maintenance" />
          <KpiCard Icon={BatteryCharging} bg="#FEF4E2" color="#D98A1A" val={fmtNum(kpis.avgBatt) + '%'} lbl="Avg Battery" />
          <KpiCard Icon={Wallet}          bg="#FDEEE6" color="#D34A08" val={fmtRs(kpis.totalCost)}       lbl="Total Daily Cost" />
        </div>

        <div className="grid-2" style={{ marginBottom: '1.5rem' }}>
          <div className="card">
            <div className="sec-head">
              <h3><Bell size={17} color="#D34A08" /> Active Alerts</h3>
              <span className="badge badge-danger">{alerts.length}</span>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: '.6rem', maxHeight: 300, overflowY: 'auto' }}>
              {alerts.map((t, i) => {
                let color = '#D98A1A'
                let Icon = AlertTriangle
                let title = `Battery Alert — ${t.vehicle_id}`
                let sub = `${t.battery_percentage}% remaining`
                if (t.battery_percentage < 20) {
                  color = '#D93829'
                  Icon = AlertTriangle
                  title = `Critical Battery — ${t.vehicle_id}`
                  sub = `${t.battery_percentage}% remaining`
                } else if (t.battery_health_percent < 85) {
                  color = '#D98A1A'
                  Icon = BatteryCharging
                  title = `Battery Health Low — ${t.vehicle_id}`
                  sub = `Health: ${t.battery_health_percent}%`
                } else if (t.last_service_days > 200) {
                  color = '#646874'
                  Icon = Wrench
                  title = `Service Overdue — ${t.vehicle_id}`
                  sub = `${t.last_service_days} days since service`
                }
                return (
                  <div key={i} style={{ display: 'flex', alignItems: 'center', gap: '.75rem', padding: '.75rem .9rem', background: 'var(--surface-2)', borderRadius: 12, borderLeft: `3px solid ${color}` }}>
                    <Icon size={17} color={color} style={{ flexShrink: 0 }} />
                    <div>
                      <div style={{ fontSize: '.85rem', fontWeight: 700 }}>{title}</div>
                      <div style={{ fontSize: '.75rem', color: 'var(--muted)' }}>{sub}</div>
                    </div>
                  </div>
                )
              })}
              {!alerts.length && (
                <div style={{ display: 'flex', alignItems: 'center', gap: '.5rem', color: 'var(--success)', fontSize: '.86rem', fontWeight: 600 }}>
                  <CheckCircle2 size={17} /> No active alerts
                </div>
              )}
            </div>
          </div>

          <div className="card">
            <div className="sec-head">
              <h3><Zap size={17} color="#4D6CFA" /> Weekly Energy Usage</h3>
            </div>
            <ResponsiveContainer width="100%" height={270}>
              <AreaChart data={weeklyData}>
                <defs>
                  <linearGradient id="eg" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#4D6CFA" stopOpacity={0.25} />
                    <stop offset="95%" stopColor="#4D6CFA" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#EAE2D0" />
                <XAxis dataKey="day" stroke="#646874" fontSize={11} />
                <YAxis stroke="#646874" fontSize={11} />
                <Tooltip contentStyle={{ background: '#FFFFFF', border: '1px solid #E8DFCE', borderRadius: 10, color: '#1A1B25' }} />
                <Area type="monotone" dataKey="energy" stroke="#4D6CFA" strokeWidth={2.5} fill="url(#eg)" name="kWh" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card" style={{ marginBottom: '1.5rem' }}>
          <div className="sec-head">
            <h3><Users size={17} color="#4F9A31" /> Driver Performance</h3>
          </div>
          <div className="tbl-wrap">
            <table>
              <thead>
                <tr>
                  <th>Driver ID</th>
                  <th>Avg Score</th>
                  <th>Total Distance</th>
                  <th>Avg Battery</th>
                  <th>Rating</th>
                </tr>
              </thead>
              <tbody>
                {driverPerf.map(d => (
                  <tr key={d.id}>
                    <td><span style={{ fontFamily: 'var(--font-mono)', fontSize: '.82rem', color: 'var(--primary)', fontWeight: 700 }}>{d.id}</span></td>
                    <td>
                      <div style={{ display: 'flex', alignItems: 'center', gap: '.6rem' }}>
                        <div style={{ flex: 1, height: 6, background: '#EAE2D0', borderRadius: 3, maxWidth: 160 }}>
                          <div style={{ width: `${d.avgScore}%`, height: '100%', borderRadius: 3, background: getScoreColor(d.avgScore) }} />
                        </div>
                        <span style={{ fontSize: '.82rem', fontWeight: 700 }}>{fmtNum(d.avgScore)}</span>
                      </div>
                    </td>
                    <td>{fmtNum(d.totalDist)} km</td>
                    <td>
                      <span style={{ color: getBattColor(d.avgBatt), fontWeight: 700 }}>{fmtNum(d.avgBatt)}%</span>
                    </td>
                    <td>
                      <span className={`badge ${d.avgScore >= 75 ? 'badge-success' : d.avgScore >= 50 ? 'badge-warning' : 'badge-danger'}`}>
                        {d.avgScore >= 75 ? 'Good' : d.avgScore >= 50 ? 'Average' : 'Needs Review'}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="card">
          <div className="sec-head">
            <h3><Route size={17} color="#7C5CFA" /> Recent Trips</h3>
            <span className="badge badge-primary">{trips.length} total</span>
          </div>
          <div className="tbl-wrap">
            <table>
              <thead>
                <tr>
                  <th>Driver</th>
                  <th>Vehicle</th>
                  <th>Route</th>
                  <th>Distance</th>
                  <th>Battery</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {recentTrips.map((t, i) => (
                  <tr key={i}>
                    <td style={{ fontFamily: 'var(--font-mono)', fontSize: '.8rem', color: 'var(--primary)', fontWeight: 700 }}>{t.driver_id}</td>
                    <td style={{ fontFamily: 'var(--font-mono)', fontSize: '.8rem' }}>{t.vehicle_id}</td>
                    <td>{t.start_location} → {t.destination}</td>
                    <td>{fmtNum(t.distance_travelled_km)} km</td>
                    <td style={{ color: getBattColor(t.battery_percentage), fontWeight: 700 }}>{t.battery_percentage}%</td>
                    <td>
                      <span className={`badge ${t.vehicle_status === 'Active' ? 'badge-success' : t.vehicle_status === 'Under Maintenance' ? 'badge-danger' : 'badge-warning'}`}>
                        {t.vehicle_status}
                      </span>
                    </td>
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
