import { useMemo } from 'react'
import {
  Activity,
  AlertTriangle,
  BatteryCharging,
  Bell,
  Car,
  CheckCircle2,
  LayoutDashboard,
  MapPin,
  Route,
  Wallet,
  Wrench,
  Zap,
} from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import { useDataStore } from '@/store/dataStore'
import { avg, sum, fmtRs, fmtNum, getBattColor, getScoreColor } from '@/utils/format'

function InfoRow({ label, value }: { label: string; value: string }) {
  return (
    <div style={{ display: 'flex', justifyContent: 'space-between', padding: '.6rem 0', borderBottom: '1px solid var(--border)', fontSize: '.85rem' }}>
      <span style={{ color: 'var(--muted)' }}>{label}</span>
      <span style={{ fontWeight: 700 }}>{value}</span>
    </div>
  )
}

export default function DriverDashboard() {
  const user = useAuthStore(s => s.user)
  const { getDriverTrips } = useDataStore()
  const trips = useMemo(() => getDriverTrips(user?.id || ''), [user, getDriverTrips])
  const latest = trips[0]

  const stats = useMemo(() => ({
    totalDist: sum(trips.map(t => t.distance_travelled_km)),
    totalCost: sum(trips.map(t => t.total_trip_cost)),
    avgScore: avg(trips.map(t => t.driver_score)),
    totalEnergy: sum(trips.map(t => t.energy_consumed_kwh)),
  }), [trips])

  const alerts = useMemo(() => {
    if (!latest) return []
    const a: { cls: string; Icon: React.ElementType; title: string; sub: string }[] = []
    if (latest.battery_percentage < 20) a.push({ cls: '#D93829', Icon: AlertTriangle, title: 'Critical Battery', sub: `${latest.battery_percentage}% — charge immediately` })
    if (latest.battery_percentage < 30) a.push({ cls: '#D98A1A', Icon: AlertTriangle, title: 'Low Battery', sub: `${latest.battery_percentage}% — find a charging station` })
    if (latest.battery_health_percent < 85) a.push({ cls: '#D98A1A', Icon: BatteryCharging, title: 'Battery Health Low', sub: `Health: ${latest.battery_health_percent}%` })
    if (latest.tire_health_percent < 60) a.push({ cls: '#D98A1A', Icon: Wrench, title: 'Tire Wear', sub: `Tire health: ${latest.tire_health_percent}%` })
    if (latest.driver_score < 50) a.push({ cls: '#D98A1A', Icon: Activity, title: 'Low Eco Score', sub: `Score: ${fmtNum(latest.driver_score)} — check performance tab` })
    return a
  }, [latest])

  const hour = new Date().getHours()
  const greeting = hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening'
  const scoreColor = getScoreColor(stats.avgScore)
  const r = 52; const circ = 2 * Math.PI * r
  const scoreStroke = circ * (1 - stats.avgScore / 100)

  if (!latest) {
    return (
      <div className="page">
        <div className="topbar">
          <div className="topbar-title"><LayoutDashboard size={20} color="#4D6CFA" /> My Dashboard</div>
        </div>
        <div className="page-body" style={{ color: 'var(--muted)' }}>
          No trip data found for {user?.id}. Contact your fleet manager.
        </div>
      </div>
    )
  }

  return (
    <div className="page fade-up">
      <div className="topbar">
        <div className="topbar-title"><LayoutDashboard size={20} color="#4D6CFA" /> Driver Dashboard</div>
        <div className="topbar-right">
          <span style={{ fontSize: '.84rem', color: 'var(--muted)', fontWeight: 600 }}>{user?.id}</span>
        </div>
      </div>

      <div className="page-body">
        <div className="card" style={{ marginBottom: '1.5rem', background: 'linear-gradient(135deg, #FFF9DB 0%, #FFFFFF 100%)', borderColor: '#EBD98A', display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: '1rem' }}>
          <div>
            <div style={{ fontFamily: 'var(--font-display)', fontSize: '1.35rem', fontWeight: 700 }}>
              {greeting}, {user?.name?.replace('Driver_', 'Driver ') || 'Driver'}
            </div>
            <p style={{ color: 'var(--muted)', fontSize: '.88rem', marginTop: '.25rem' }}>
              Vehicle: {latest.vehicle_id} · {latest.vehicle_make} {latest.vehicle_model}
            </p>
          </div>
          <span className="badge badge-info"><Car size={13} /> {latest.registration_number}</span>
        </div>

        <div className="kpi-grid">
          {[
            { Icon: BatteryCharging, bg: '#EBF5E6', color: '#4F9A31', val: fmtNum(latest.battery_percentage) + '%', lbl: 'Current Battery' },
            { Icon: Route,           bg: '#ECF0FF', color: '#4D6CFA', val: fmtNum(stats.totalDist) + ' km',          lbl: 'Total Distance' },
            { Icon: Activity,        bg: '#F0ECFF', color: '#7C5CFA', val: fmtNum(stats.avgScore),                  lbl: 'Avg Eco Score' },
            { Icon: Zap,             bg: '#FEF4E2', color: '#D98A1A', val: fmtNum(stats.totalEnergy) + ' kWh',       lbl: 'Energy Used' },
            { Icon: Wallet,          bg: '#FDEEE6', color: '#D34A08', val: fmtRs(stats.totalCost),                  lbl: 'Total Cost' },
            { Icon: MapPin,          bg: '#EBF5E6', color: '#4F9A31', val: fmtNum(latest.remaining_range_km) + ' km', lbl: 'Remaining Range' },
          ].map(({ Icon, bg, color, val, lbl }) => (
            <div key={lbl} className="kpi-card">
              <div className="kpi-icon" style={{ background: bg, color }}><Icon size={20} strokeWidth={2.1} /></div>
              <div><div className="kpi-val">{val}</div><div className="kpi-lbl">{lbl}</div></div>
            </div>
          ))}
        </div>

        <div className="grid-2" style={{ marginBottom: '1.5rem' }}>
          <div className="card">
            <div className="sec-head">
              <h3><BatteryCharging size={17} color="#4F9A31" /> Battery Status</h3>
              <span className={`badge ${latest.charging_status === 'Fully Charged' ? 'badge-success' : latest.charging_status === 'Charging' ? 'badge-info' : 'badge-warning'}`}>{latest.charging_status}</span>
            </div>
            <div style={{ marginBottom: '1rem' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '.78rem', marginBottom: '.4rem' }}>
                <span style={{ color: 'var(--muted)', fontWeight: 600 }}>Charge Level</span>
                <span style={{ color: getBattColor(latest.battery_percentage), fontWeight: 700 }}>{latest.battery_percentage}%</span>
              </div>
              <div className="prog-track" style={{ height: 10 }}>
                <div className={`prog-fill ${latest.battery_percentage > 50 ? 'prog-green' : latest.battery_percentage > 25 ? 'prog-amber' : 'prog-red'}`} style={{ width: `${latest.battery_percentage}%` }} />
              </div>
            </div>
            <InfoRow label="Health" value={latest.battery_health_percent + '%'} />
            <InfoRow label="Temperature" value={fmtNum(latest.battery_temperature) + '°C'} />
            <InfoRow label="Voltage" value={fmtNum(latest.battery_voltage) + ' V'} />
            <InfoRow label="Cycles" value={String(latest.charging_cycles)} />
            <InfoRow label="Charger" value={latest.charger_type} />
          </div>

          <div className="card" style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: '.5rem' }}>
            <h3 style={{ fontFamily: 'var(--font-display)', alignSelf: 'flex-start', display: 'inline-flex', alignItems: 'center', gap: '.5rem' }}>
              <Activity size={17} color="#7C5CFA" /> Eco Score
            </h3>
            <svg width="150" height="150" viewBox="0 0 150 150">
              <circle cx="75" cy="75" r={r} fill="none" stroke="#EAE2D0" strokeWidth="10" />
              <circle cx="75" cy="75" r={r} fill="none" stroke={scoreColor} strokeWidth="10"
                strokeDasharray={circ} strokeDashoffset={scoreStroke} strokeLinecap="round"
                style={{ transform: 'rotate(-90deg)', transformOrigin: '75px 75px', transition: 'stroke-dashoffset 1s ease' }} />
              <text x="75" y="80" textAnchor="middle" fill={scoreColor} fontSize="26" fontWeight="800" fontFamily="Fraunces">{Math.round(stats.avgScore)}</text>
              <text x="75" y="96" textAnchor="middle" fill="#646874" fontSize="11">/ 100</text>
            </svg>
            <span className={`badge ${stats.avgScore >= 75 ? 'badge-success' : stats.avgScore >= 50 ? 'badge-warning' : 'badge-danger'}`} style={{ fontSize: '.82rem' }}>
              {stats.avgScore >= 75 ? 'Excellent' : stats.avgScore >= 50 ? 'Average' : 'Needs Improvement'}
            </span>
            <div style={{ width: '100%', marginTop: '.5rem' }}>
              <InfoRow label="Harsh Braking" value={String(latest.harsh_braking_count)} />
              <InfoRow label="Sudden Accel" value={String(latest.sudden_acceleration_count)} />
              <InfoRow label="Overspeed Events" value={String(latest.overspeed_count)} />
            </div>
          </div>
        </div>

        <div className="grid-2">
          <div className="card">
            <div className="sec-head"><h3><MapPin size={17} color="#4D6CFA" /> Latest Trip</h3></div>
            <InfoRow label="From" value={latest.start_location} />
            <InfoRow label="To" value={latest.destination} />
            <InfoRow label="Distance" value={fmtNum(latest.distance_travelled_km) + ' km'} />
            <InfoRow label="Duration" value={latest.trip_duration_min + ' min'} />
            <InfoRow label="Speed" value={fmtNum(latest.speed_kmph) + ' km/h'} />
            <InfoRow label="Weather" value={latest.weather_condition} />
            <InfoRow label="Traffic" value={latest.traffic_level} />
            <InfoRow label="Energy Used" value={fmtNum(latest.energy_consumed_kwh) + ' kWh'} />
            <InfoRow label="Trip Cost" value={fmtRs(latest.total_trip_cost)} />
          </div>

          <div className="card">
            <div className="sec-head"><h3><Bell size={17} color="#D34A08" /> My Alerts</h3></div>
            {alerts.length ? alerts.map(({ cls, Icon, title, sub }, i) => (
              <div key={i} style={{ display: 'flex', alignItems: 'center', gap: '.75rem', padding: '.75rem .9rem', background: 'var(--surface-2)', borderRadius: 12, borderLeft: `3px solid ${cls}`, marginBottom: '.55rem' }}>
                <Icon size={17} color={cls} style={{ flexShrink: 0 }} />
                <div>
                  <div style={{ fontSize: '.84rem', fontWeight: 700 }}>{title}</div>
                  <div style={{ fontSize: '.75rem', color: 'var(--muted)' }}>{sub}</div>
                </div>
              </div>
            )) : (
              <div style={{ display: 'flex', alignItems: 'center', gap: '.5rem', color: 'var(--success)', fontSize: '.88rem', fontWeight: 600 }}>
                <CheckCircle2 size={17} /> No alerts — great driving!
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
