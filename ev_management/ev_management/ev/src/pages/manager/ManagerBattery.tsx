import { useMemo } from 'react'
import { AlertTriangle, BatteryCharging, CheckCircle2, ShieldAlert } from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import { useDataStore } from '@/store/dataStore'
import { avg, fmtNum } from '@/utils/format'
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts'

export default function ManagerBattery() {
  const user = useAuthStore(s => s.user)
  const { getManagerTrips } = useDataStore()
  const trips = useMemo(() => getManagerTrips(user?.id || ''), [user, getManagerTrips])

  const vehicles = useMemo(() => {
    const seen = new Set<string>()
    return trips.filter(t => { if (seen.has(t.vehicle_id)) return false; seen.add(t.vehicle_id); return true })
      .sort((a, b) => a.battery_percentage - b.battery_percentage)
  }, [trips])

  const kpis = useMemo(() => ({
    avgBatt: avg(trips.map(t => t.battery_percentage)),
    critical: vehicles.filter(v => v.battery_percentage < 20).length,
    warning: vehicles.filter(v => v.battery_percentage >= 20 && v.battery_percentage < 50).length,
    healthy: vehicles.filter(v => v.battery_percentage >= 50).length,
  }), [trips, vehicles])

  const chartData = useMemo(() =>
    vehicles.slice(0, 12).map(v => ({ id: v.vehicle_id, soc: v.battery_percentage, health: v.battery_health_percent }))
  , [vehicles])

  return (
    <div className="page fade-up">
      <div className="topbar">
        <div className="topbar-title">
          <BatteryCharging size={20} color="#4F9A31" />
          <span>Battery Health</span>
        </div>
      </div>

      <div className="page-body">
        <div className="kpi-grid cols-4">
          {[
            { Icon: BatteryCharging, bg: '#ECF0FF', color: '#4D6CFA', val: fmtNum(kpis.avgBatt) + '%', lbl: 'Avg Fleet Battery' },
            { Icon: ShieldAlert,     bg: '#FDECEC', color: '#D93829', val: String(kpis.critical),     lbl: 'Critical (<20%)' },
            { Icon: AlertTriangle,   bg: '#FEF4E2', color: '#D98A1A', val: String(kpis.warning),      lbl: 'Warning (20–50%)' },
            { Icon: CheckCircle2,    bg: '#EBF5E6', color: '#4F9A31', val: String(kpis.healthy),      lbl: 'Healthy (>50%)' },
          ].map(({ Icon, bg, color, val, lbl }) => (
            <div key={lbl} className="kpi-card">
              <div className="kpi-icon" style={{ background: bg, color }}><Icon size={20} strokeWidth={2.1} /></div>
              <div><div className="kpi-val">{val}</div><div className="kpi-lbl">{lbl}</div></div>
            </div>
          ))}
        </div>

        <div className="card" style={{ marginBottom: '1.5rem' }}>
          <div className="sec-head"><h3>Battery SOC vs Health by Vehicle</h3></div>
          <ResponsiveContainer width="100%" height={280}>
            <BarChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#EAE2D0" />
              <XAxis dataKey="id" stroke="#646874" fontSize={10} />
              <YAxis stroke="#646874" fontSize={11} domain={[0, 100]} />
              <Tooltip contentStyle={{ background: '#FFFFFF', border: '1px solid #E8DFCE', borderRadius: 10, color: '#1A1B25' }} />
              <Bar dataKey="soc" fill="#6EB43F" name="Battery %" radius={[5, 5, 0, 0]} />
              <Bar dataKey="health" fill="#4D6CFA" name="Health %" radius={[5, 5, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>

        <div className="card">
          <div className="sec-head"><h3>All Vehicles — Battery Status</h3></div>
          <div className="tbl-wrap">
            <table>
              <thead><tr><th>Vehicle</th><th>Driver</th><th>Battery %</th><th>Health %</th><th>Temp °C</th><th>Cycles</th><th>Charging</th><th>Alert</th></tr></thead>
              <tbody>
                {vehicles.map((t, i) => (
                  <tr key={i} style={{ background: t.battery_percentage < 20 ? '#FFF7F7' : t.battery_percentage < 50 ? '#FFFDF6' : '' }}>
                    <td><span style={{ fontFamily: 'var(--font-mono)', fontSize: '.8rem', color: 'var(--primary)', fontWeight: 700 }}>{t.vehicle_id}</span></td>
                    <td style={{ fontSize: '.8rem' }}>{t.driver_id}</td>
                    <td>
                      <div style={{ minWidth: 105 }}>
                        <div style={{ fontSize: '.75rem', fontWeight: 700, marginBottom: 3, color: t.battery_percentage < 20 ? 'var(--danger)' : t.battery_percentage < 50 ? 'var(--warning)' : 'var(--success)' }}>{t.battery_percentage}%</div>
                        <div className="prog-track"><div className={`prog-fill ${t.battery_percentage > 50 ? 'prog-green' : t.battery_percentage > 25 ? 'prog-amber' : 'prog-red'}`} style={{ width: `${t.battery_percentage}%` }} /></div>
                      </div>
                    </td>
                    <td>{t.battery_health_percent}%</td>
                    <td>{fmtNum(t.battery_temperature)}°C</td>
                    <td>{t.charging_cycles}</td>
                    <td><span className={`badge ${t.charging_status === 'Fully Charged' ? 'badge-success' : t.charging_status === 'Charging' ? 'badge-info' : 'badge-warning'}`}>{t.charging_status}</span></td>
                    <td>{t.battery_alert_flag ? <span className="badge badge-danger">Alert</span> : <span style={{ color: 'var(--muted)', fontSize: '.76rem' }}>OK</span>}</td>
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
