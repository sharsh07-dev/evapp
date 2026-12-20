import { useMemo } from 'react'
import { Calendar, Route, TrendingUp, Wallet, Wrench, Zap } from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import { useDataStore } from '@/store/dataStore'
import { avg, sum, fmtRs, fmtNum } from '@/utils/format'
import { AreaChart, Area, BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid } from 'recharts'

export default function ManagerCost() {
  const user = useAuthStore(s => s.user)
  const { getManagerTrips } = useDataStore()
  const trips = useMemo(() => getManagerTrips(user?.id || ''), [user, getManagerTrips])

  const kpis = useMemo(() => ({
    totalEnergy: sum(trips.map(t => t.energy_consumed_kwh)),
    totalCost: sum(trips.map(t => t.total_trip_cost)),
    avgPerKm: avg(trips.map(t => t.cost_per_km)),
    totalMaint: sum(trips.map(t => t.maintenance_cost_rs)),
  }), [trips])

  const monthlyData = useMemo(() => {
    const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
    return months.map((m, i) => {
      const monthTrips = trips.filter(t => t.month === ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'][i])
      return {
        month: m,
        energy: sum(monthTrips.map(t => t.energy_consumed_kwh)),
        cost: sum(monthTrips.map(t => t.daily_energy_cost)),
        maint: sum(monthTrips.map(t => t.maintenance_cost_rs)),
      }
    }).filter(d => d.cost > 0)
  }, [trips])

  const driverCosts = useMemo(() => {
    const map: Record<string, number[]> = {}
    trips.forEach(t => { if (!map[t.driver_id]) map[t.driver_id] = []; map[t.driver_id].push(t.total_trip_cost) })
    return Object.entries(map).map(([id, costs]) => ({ id, total: sum(costs), avg: avg(costs) })).sort((a, b) => b.total - a.total)
  }, [trips])

  return (
    <div className="page fade-up">
      <div className="topbar">
        <div className="topbar-title">
          <Wallet size={20} color="#D34A08" />
          <span>Cost Analysis</span>
        </div>
      </div>

      <div className="page-body">
        <div className="kpi-grid cols-4">
          {[
            { Icon: Zap,    bg: '#EBF5E6', color: '#4F9A31', val: fmtNum(kpis.totalEnergy) + ' kWh', lbl: 'Total Energy' },
            { Icon: Wallet, bg: '#ECF0FF', color: '#4D6CFA', val: fmtRs(kpis.totalCost),            lbl: 'Total Trip Cost' },
            { Icon: Route,  bg: '#FEF4E2', color: '#D98A1A', val: '₹' + fmtNum(kpis.avgPerKm) + '/km', lbl: 'Avg Cost / km' },
            { Icon: Wrench, bg: '#FDECEC', color: '#D93829', val: fmtRs(kpis.totalMaint),           lbl: 'Maintenance Cost' },
          ].map(({ Icon, bg, color, val, lbl }) => (
            <div key={lbl} className="kpi-card">
              <div className="kpi-icon" style={{ background: bg, color }}><Icon size={20} strokeWidth={2.1} /></div>
              <div><div className="kpi-val">{val}</div><div className="kpi-lbl">{lbl}</div></div>
            </div>
          ))}
        </div>

        <div className="grid-2" style={{ marginBottom: '1.5rem' }}>
          <div className="card">
            <div className="sec-head"><h3><Calendar size={17} color="#D34A08" /> Monthly Energy Cost Trend</h3></div>
            <ResponsiveContainer width="100%" height={260}>
              <AreaChart data={monthlyData}>
                <defs>
                  <linearGradient id="cg" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#D34A08" stopOpacity={0.25} />
                    <stop offset="95%" stopColor="#D34A08" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#EAE2D0" />
                <XAxis dataKey="month" stroke="#646874" fontSize={11} />
                <YAxis stroke="#646874" fontSize={11} />
                <Tooltip contentStyle={{ background: '#FFFFFF', border: '1px solid #E8DFCE', borderRadius: 10, color: '#1A1B25' }}
                  formatter={(v: number) => fmtRs(v)} />
                <Area type="monotone" dataKey="cost" stroke="#D34A08" strokeWidth={2.5} fill="url(#cg)" name="Energy Cost" />
              </AreaChart>
            </ResponsiveContainer>
          </div>

          <div className="card">
            <div className="sec-head"><h3><TrendingUp size={17} color="#4D6CFA" /> Energy vs Maintenance Cost</h3></div>
            <ResponsiveContainer width="100%" height={260}>
              <BarChart data={monthlyData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#EAE2D0" />
                <XAxis dataKey="month" stroke="#646874" fontSize={11} />
                <YAxis stroke="#646874" fontSize={11} />
                <Tooltip contentStyle={{ background: '#FFFFFF', border: '1px solid #E8DFCE', borderRadius: 10, color: '#1A1B25' }}
                  formatter={(v: number) => fmtRs(v)} />
                <Bar dataKey="energy" fill="#4D6CFA" name="Energy" radius={[5, 5, 0, 0]} />
                <Bar dataKey="maint" fill="#D93829" name="Maintenance" radius={[5, 5, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card">
          <div className="sec-head"><h3>Cost per Driver</h3></div>
          <div className="tbl-wrap">
            <table>
              <thead><tr><th>Driver</th><th>Total Trip Cost</th><th>Avg per Trip</th><th>Share</th></tr></thead>
              <tbody>
                {driverCosts.map(d => (
                  <tr key={d.id}>
                    <td style={{ fontFamily: 'var(--font-mono)', fontSize: '.8rem', color: 'var(--primary)', fontWeight: 700 }}>{d.id}</td>
                    <td>{fmtRs(d.total)}</td>
                    <td>{fmtRs(d.avg)}</td>
                    <td>
                      <div style={{ display: 'flex', alignItems: 'center', gap: '.5rem' }}>
                        <div style={{ flex: 1, height: 6, background: '#EAE2D0', borderRadius: 3 }}>
                          <div style={{ width: `${(d.total / Math.max(kpis.totalCost, 1)) * 100}%`, height: '100%', borderRadius: 3, background: 'var(--primary)' }} />
                        </div>
                        <span style={{ fontSize: '.75rem', color: 'var(--muted)' }}>{fmtNum((d.total / Math.max(kpis.totalCost, 1)) * 100)}%</span>
                      </div>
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
