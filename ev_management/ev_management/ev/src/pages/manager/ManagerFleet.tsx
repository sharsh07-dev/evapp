import { useMemo, useState } from 'react'
import { AlertTriangle, Car, Wrench } from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import { useDataStore } from '@/store/dataStore'
import { fmtNum, getBattColor } from '@/utils/format'

export default function ManagerFleet() {
  const user = useAuthStore(s => s.user)
  const { getManagerTrips } = useDataStore()
  const trips = useMemo(() => getManagerTrips(user?.id || ''), [user, getManagerTrips])
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('All')

  const vehicles = useMemo(() => {
    const seen = new Set<string>()
    return trips.filter(t => {
      if (seen.has(t.vehicle_id)) return false
      seen.add(t.vehicle_id); return true
    }).filter(t => {
      const q = search.toLowerCase()
      const matchSearch = !q || t.vehicle_id.toLowerCase().includes(q) || t.vehicle_make.toLowerCase().includes(q) || t.vehicle_model.toLowerCase().includes(q)
      const matchStatus = statusFilter === 'All' || t.vehicle_status === statusFilter
      return matchSearch && matchStatus
    })
  }, [trips, search, statusFilter])

  const statuses = ['All', 'Active', 'Under Maintenance', 'Inactive']

  return (
    <div className="page fade-up">
      <div className="topbar">
        <div className="topbar-title">
          <Car size={20} color="#4D6CFA" />
          <span>Fleet Overview</span>
        </div>
        <div className="topbar-right">
          <span style={{ fontSize: '.84rem', color: 'var(--muted)', fontWeight: 600 }}>{vehicles.length} vehicles</span>
        </div>
      </div>

      <div className="page-body">
        <div style={{ display: 'flex', gap: '1rem', marginBottom: '1.5rem', flexWrap: 'wrap', alignItems: 'center' }}>
          <input className="input" style={{ maxWidth: 300 }} placeholder="Search vehicle, make, model..." value={search} onChange={e => setSearch(e.target.value)} />
          <div style={{ display: 'flex', gap: '.5rem', flexWrap: 'wrap' }}>
            {statuses.map(s => (
              <button key={s} onClick={() => setStatusFilter(s)}
                className={`btn btn-sm ${statusFilter === s ? 'btn-primary' : 'btn-ghost'}`}>{s}</button>
            ))}
          </div>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(290px, 1fr))', gap: '1.15rem' }}>
          {vehicles.map((t, i) => {
            const battColor = getBattColor(t.battery_percentage)
            const statusColor = t.vehicle_status === 'Active' ? '#4F9A31' : t.vehicle_status === 'Under Maintenance' ? '#D93829' : '#D98A1A'
            return (
              <div key={i} className="card" style={{ position: 'relative', overflow: 'hidden' }}>
                <div style={{ position: 'absolute', top: 0, left: 0, right: 0, height: 3, background: battColor }} />
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '.9rem', gap: '.5rem' }}>
                  <div>
                    <div style={{ fontFamily: 'var(--font-mono)', fontSize: '.8rem', color: 'var(--primary)', fontWeight: 700, marginBottom: '.2rem' }}>{t.vehicle_id}</div>
                    <div style={{ fontFamily: 'var(--font-display)', fontWeight: 700, fontSize: '1rem' }}>{t.vehicle_make} {t.vehicle_model}</div>
                    <div style={{ fontSize: '.76rem', color: 'var(--muted)' }}>{t.car_type} · {t.manufacture_year}</div>
                  </div>
                  <span className="badge" style={{ background: `${statusColor}18`, color: statusColor, border: `1px solid ${statusColor}44` }}>
                    {t.vehicle_status}
                  </span>
                </div>

                <div style={{ marginBottom: '.9rem' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '.78rem', marginBottom: '.35rem' }}>
                    <span style={{ color: 'var(--muted)', fontWeight: 600 }}>Battery</span>
                    <span style={{ color: battColor, fontWeight: 700 }}>{fmtNum(t.battery_percentage)}%</span>
                  </div>
                  <div className="prog-track">
                    <div className={`prog-fill ${t.battery_percentage > 50 ? 'prog-green' : t.battery_percentage > 25 ? 'prog-amber' : 'prog-red'}`}
                      style={{ width: `${t.battery_percentage}%` }} />
                  </div>
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '.55rem', fontSize: '.78rem' }}>
                  {[
                    ['Reg', t.registration_number],
                    ['Battery kWh', t.battery_capacity_kwh + ' kWh'],
                    ['Driver', t.driver_id],
                    ['Charging', t.charging_status],
                  ].map(([l, v]) => (
                    <div key={l} style={{ background: 'var(--surface-2)', borderRadius: 8, padding: '.5rem .65rem' }}>
                      <div style={{ color: 'var(--muted)', fontSize: '.68rem', fontWeight: 600 }}>{l}</div>
                      <div style={{ fontWeight: 700, fontFamily: l === 'Reg' || l === 'Driver' ? 'var(--font-mono)' : 'inherit', fontSize: '.78rem' }}>{v}</div>
                    </div>
                  ))}
                </div>

                <div style={{ marginTop: '.9rem', display: 'flex', gap: '.45rem', flexWrap: 'wrap' }}>
                  <span className={`badge ${t.battery_health_percent > 90 ? 'badge-success' : t.battery_health_percent > 75 ? 'badge-warning' : 'badge-danger'}`}>
                    Health {t.battery_health_percent}%
                  </span>
                  {t.battery_alert_flag && (
                    <span className="badge badge-danger">
                      <AlertTriangle size={12} /> Alert
                    </span>
                  )}
                  {t.tire_health_percent < 60 && (
                    <span className="badge badge-warning">
                      <Wrench size={12} /> Tires
                    </span>
                  )}
                </div>
              </div>
            )
          })}
        </div>
      </div>
    </div>
  )
}
