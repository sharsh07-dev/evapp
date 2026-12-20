import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  BatteryCharging,
  Check,
  Eye,
  EyeOff,
  Lock,
  MapPin,
  Shield,
  Sparkles,
  Zap,
} from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import { useDataStore } from '@/store/dataStore'
import toast from 'react-hot-toast'

const DEMO_ACCOUNTS = [
  { label: 'Manager', name: 'Manager_01', id: 'MGR001', password: 'Admin@123', role: 'manager' as const, color: '#4D6CFA' },
  { label: 'Manager', name: 'Manager_02', id: 'MGR002', password: 'Admin@123', role: 'manager' as const, color: '#6EB43F' },
  { label: 'Driver',  name: 'Driver_001', id: 'DR0001', password: 'Driver@123', role: 'driver' as const, color: '#D34A08' },
  { label: 'Driver',  name: 'Driver_002', id: 'DR0002', password: 'Driver@123', role: 'driver' as const, color: '#7C5CFA' },
  { label: 'Driver',  name: 'Driver_003', id: 'DR0003', password: 'Driver@123', role: 'driver' as const, color: '#F07C22' },
]

export default function LoginPage() {
  const navigate = useNavigate()
  const login = useAuthStore(s => s.login)
  const { managers, drivers, trips, liveLocations } = useDataStore()

  const [tab, setTab] = useState<'manager' | 'driver'>('manager')
  const [id, setId] = useState('MGR001')
  const [password, setPassword] = useState('Admin@123')
  const [error, setError] = useState('')
  const [showPw, setShowPw] = useState(false)

  const getAdminPasswords = () => {
    const s = localStorage.getItem('vf_admin_pw')
    if (!s) {
      const d: Record<string, string> = {}
      managers.forEach(m => { d[m.manager_id] = 'Admin@123' })
      localStorage.setItem('vf_admin_pw', JSON.stringify(d))
      return d
    }
    return JSON.parse(s)
  }

  const getDriverPasswords = () => {
    const s = localStorage.getItem('vf_driver_pw')
    if (!s) {
      const d: Record<string, string> = {}
      drivers.forEach(dr => { d[dr.driver_id] = 'Driver@123' })
      localStorage.setItem('vf_driver_pw', JSON.stringify(d))
      return d
    }
    return JSON.parse(s)
  }

  const handleLogin = (e: React.FormEvent) => {
    e.preventDefault()
    setError('')
    const uid = id.trim().toUpperCase()

    if (tab === 'manager') {
      const mgr = managers.find(m => m.manager_id === uid)
      if (!mgr) { setError('Manager ID not found.'); return }
      const pws = getAdminPasswords()
      if (pws[uid] !== password) { setError('Incorrect password.'); return }
      login({ id: mgr.manager_id, name: mgr.manager_name, email: mgr.manager_email, role: 'manager' })
      toast.success(`Welcome back, ${mgr.manager_name}`)
      navigate('/manager/dashboard')
    } else {
      const drv = drivers.find(d => d.driver_id === uid || d.email.toLowerCase() === id.toLowerCase())
      if (!drv) { setError('Driver ID not found. Use format DR0001 or your registered email.'); return }
      const pws = getDriverPasswords()
      if (pws[drv.driver_id] !== password) { setError('Incorrect password. Default is Driver@123'); return }
      login({ id: drv.driver_id, name: drv.driver_name, email: drv.email, role: 'driver', managerId: drv.fleet_manager_id })
      toast.success(`Welcome, ${drv.driver_name}`)
      navigate('/driver/dashboard')
    }
  }

  const autofill = (acc: typeof DEMO_ACCOUNTS[0]) => {
    setTab(acc.role)
    setId(acc.id)
    setPassword(acc.password)
    setError('')
  }

  const liveCount = Object.keys(liveLocations || {}).length

  return (
    <div style={{ minHeight: '100vh', background: 'var(--secondary)', display: 'flex', flexDirection: 'column' }}>
      <header className="yf-navbar">
        <div className="yf-brand">
          <div className="yf-brand-mark"><Zap size={17} strokeWidth={2.3} /></div>
          <span>VoltFleet</span>
        </div>

        <nav className="yf-nav-links">
          <a href="#capabilities" className="yf-nav-link">Features</a>
          <a href="#login-card" className="yf-nav-link active"><span className="yf-nav-dot" /> Dashboard</a>
          <a href="#capabilities" className="yf-nav-link">Battery AI</a>
          <a href="#capabilities" className="yf-nav-link">Android Sync</a>
        </nav>

        <div style={{ display: 'flex', alignItems: 'center', gap: '.75rem' }}>
          <div className="yf-pill">
            <span style={{ width: 8, height: 8, borderRadius: '50%', background: 'var(--leaf)' }} />
            <span>evseva-3f25f {liveCount > 0 ? `(${liveCount} live)` : 'Synced'}</span>
          </div>
          <button
            type="button"
            className="yf-cta-outline"
            onClick={() => document.getElementById('login-card')?.scrollIntoView({ behavior: 'smooth' })}
          >
            Sign in
          </button>
        </div>
      </header>

      {/* Hero + Sign-In Section */}
      <section style={{ maxWidth: 1180, width: '100%', margin: '0 auto', padding: '3.2rem 2rem 2.5rem', display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(340px, 1fr))', gap: '3rem', alignItems: 'center' }}>
        <div>
          <div style={{ color: 'var(--violet)', marginBottom: '.6rem' }}>
            <Sparkles size={22} strokeWidth={2.2} />
          </div>
          <h1 style={{ fontSize: 'clamp(2.3rem, 4.2vw, 3.35rem)', lineHeight: 1.08, fontWeight: 600, marginBottom: '.9rem' }}>
            Manage EV fleets, <br />
            <span className="script-accent">effortlessly.</span>
          </h1>
          <p style={{ color: 'var(--muted)', fontSize: '1rem', lineHeight: 1.65, maxWidth: 460, marginBottom: '1.6rem' }}>
            Dispatch routes, monitor battery reserves, and track riders live from your Android driver app in real time without clutter.
          </p>

          <div id="login-card" className="card" style={{ maxWidth: 450, padding: '1.6rem' }}>
            <div style={{ display: 'flex', background: 'var(--surface-2)', borderRadius: 12, padding: '.3rem', marginBottom: '1.25rem', gap: '.3rem' }}>
              {(['manager', 'driver'] as const).map(r => (
                <button
                  key={r}
                  type="button"
                  onClick={() => {
                    setTab(r)
                    setId(r === 'manager' ? 'MGR001' : 'DR0001')
                    setPassword(r === 'manager' ? 'Admin@123' : 'Driver@123')
                    setError('')
                  }}
                  style={{
                    flex: 1, padding: '.58rem', borderRadius: 9, border: 'none', cursor: 'pointer',
                    fontWeight: 700, fontSize: '.85rem', transition: 'all .2s',
                    display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: 6,
                    background: tab === r ? 'var(--surface)' : 'transparent',
                    color: tab === r ? 'var(--text)' : 'var(--muted)',
                    boxShadow: tab === r ? '0 2px 8px rgba(26,27,37,.08)' : 'none',
                  }}
                >
                  {r === 'manager' ? <Shield size={15} /> : <Zap size={15} />}
                  {r === 'manager' ? 'Fleet Manager' : 'EV Driver'}
                </button>
              ))}
            </div>

            {error && (
              <div style={{ background: '#FDECEC', border: '1px solid #F6BDBD', borderRadius: 10, padding: '.65rem .9rem', fontSize: '.83rem', color: 'var(--danger)', marginBottom: '1rem', fontWeight: 600 }}>
                {error}
              </div>
            )}

            <form onSubmit={handleLogin}>
              <div className="fg">
                <label className="label">{tab === 'manager' ? 'Manager ID (e.g. MGR001)' : 'Driver ID (e.g. DR0001) or Email'}</label>
                <input
                  className="input"
                  value={id}
                  onChange={e => setId(e.target.value)}
                  placeholder={tab === 'manager' ? 'MGR001' : 'DR0001'}
                  required
                  autoComplete="off"
                />
              </div>
              <div className="fg">
                <label className="label">Password</label>
                <div style={{ position: 'relative' }}>
                  <input
                    className="input"
                    type={showPw ? 'text' : 'password'}
                    value={password}
                    onChange={e => setPassword(e.target.value)}
                    placeholder="Enter password"
                    required
                    style={{ paddingRight: '2.8rem' }}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPw(!showPw)}
                    aria-label="Toggle password visibility"
                    style={{ position: 'absolute', right: '.8rem', top: '50%', transform: 'translateY(-50%)', background: 'none', border: 'none', cursor: 'pointer', color: 'var(--muted)', display: 'flex' }}
                  >
                    {showPw ? <EyeOff size={17} /> : <Eye size={17} />}
                  </button>
                </div>
              </div>
              <button type="submit" className="btn btn-primary btn-block" style={{ padding: '.78rem', fontSize: '.94rem', marginTop: '.35rem' }}>
                Try {tab === 'manager' ? 'Manager' : 'Driver'} Dashboard
              </button>
            </form>

            <div style={{ marginTop: '1.15rem', paddingTop: '1rem', borderTop: '1px solid var(--border)' }}>
              <div style={{ fontSize: '.72rem', color: 'var(--muted)', fontWeight: 700, textTransform: 'uppercase', letterSpacing: '.6px', marginBottom: '.55rem' }}>
                Quick Demo Accounts
              </div>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: '.45rem' }}>
                {DEMO_ACCOUNTS.map(acc => (
                  <button
                    key={acc.id}
                    type="button"
                    onClick={() => autofill(acc)}
                    style={{
                      display: 'inline-flex', alignItems: 'center', gap: 5,
                      padding: '.34rem .7rem', borderRadius: 999,
                      background: id.toUpperCase() === acc.id ? 'var(--surface-2)' : 'var(--surface)',
                      border: `1px solid ${id.toUpperCase() === acc.id ? acc.color : 'var(--border)'}`,
                      fontSize: '.75rem', fontWeight: 700, cursor: 'pointer', color: 'var(--text)',
                    }}
                  >
                    <span style={{ width: 7, height: 7, borderRadius: '50%', background: acc.color }} />
                    {acc.id}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>

        {/* Right: Cobalt Blue Circle Illustration */}
        <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center' }}>
          <div style={{ position: 'relative', width: 'min(400px, 88vw)', height: 'min(400px, 88vw)', borderRadius: '50%', background: 'var(--cobalt)', display: 'flex', alignItems: 'center', justifyContent: 'center', boxShadow: '0 24px 50px rgba(77, 108, 250, 0.25)' }}>
            <div style={{ position: 'absolute', top: '14%', right: '7%', background: 'var(--secondary)', border: '2.5px solid var(--text)', borderRadius: 24, padding: '.55rem 1.25rem', fontWeight: 800, fontSize: '1.2rem', color: 'var(--primary)', boxShadow: '4px 4px 0 var(--text)' }}>
              LIVE EV!
            </div>

            <svg width="210" height="220" viewBox="0 0 210 220" fill="none">
              <circle cx="105" cy="178" r="56" fill="rgba(255,255,255,0.12)" />
              <rect x="42" y="102" width="126" height="62" rx="18" fill="#FFE000" stroke="#1A1B25" strokeWidth="3.5" />
              <path d="M58 102 L76 70 L134 70 L152 102 Z" fill="#FFFFFF" stroke="#1A1B25" strokeWidth="3.5" strokeLinejoin="round" />
              <circle cx="72" cy="166" r="15" fill="#1A1B25" />
              <circle cx="72" cy="166" r="6" fill="#FAF6EC" />
              <circle cx="138" cy="166" r="15" fill="#1A1B25" />
              <circle cx="138" cy="166" r="6" fill="#FAF6EC" />
              <path d="M107 112 L94 134 H106 L102 152 L117 129 H105 Z" fill="#D34A08" stroke="#1A1B25" strokeWidth="1.5" />
            </svg>

            <div style={{ position: 'absolute', bottom: '22%', right: '10%', background: '#6EB43F', color: '#fff', border: '2.5px solid #1A1B25', borderRadius: 999, padding: '.3rem .7rem', fontSize: '.74rem', fontWeight: 800, display: 'inline-flex', alignItems: 'center', gap: 4 }}>
              <MapPin size={12} /> BLR 72%
            </div>
            <div style={{ position: 'absolute', bottom: '12%', right: '26%', background: '#7C5CFA', color: '#fff', border: '2.5px solid #1A1B25', borderRadius: 999, padding: '.3rem .7rem', fontSize: '.74rem', fontWeight: 800, display: 'inline-flex', alignItems: 'center', gap: 4 }}>
              <MapPin size={12} /> DELHI
            </div>
            <div style={{ position: 'absolute', bottom: '16%', left: '10%', background: '#FFFFFF', color: '#1A1B25', border: '2.5px solid #1A1B25', borderRadius: 999, padding: '.3rem .75rem', fontSize: '.74rem', fontWeight: 800, display: 'inline-flex', alignItems: 'center', gap: 4 }}>
              <Zap size={12} /> 240+ EVs
            </div>
          </div>
        </div>
      </section>

      {/* 3-Card Promise Section */}
      <section id="capabilities" style={{ maxWidth: 1180, width: '100%', margin: '0 auto', padding: '2rem 2rem 3.2rem' }}>
        <div style={{ textAlign: 'center', marginBottom: '2rem' }}>
          <h2 style={{ fontSize: 'clamp(1.85rem, 3vw, 2.5rem)', fontWeight: 600 }}>
            Promises we <span className="script-accent">actually keep</span>
          </h2>
          <p style={{ color: 'var(--muted)', fontSize: '.92rem', marginTop: '.4rem' }}>
            Already powering {drivers.length || 240}+ EV riders and {trips.length ? `${trips.length.toLocaleString()}+` : '5,000+'} telemetry trips.
          </p>
        </div>

        <div className="grid-3">
          {[
            {
              title: 'Live Android GPS Sync',
              desc: 'Riders broadcast GPS and battery SOC from the VoltOps Android app directly into Firebase Realtime Database without manual refresh.',
              pill: 'Realtime Database',
              color: '#4D6CFA',
              Icon: MapPin,
            },
            {
              title: 'Battery-Aware Dispatch',
              desc: 'Verify remaining range and reserve margins before assigning multi-stop routes and flag low-SOC alerts automatically.',
              pill: 'Smart Feasibility',
              color: '#6EB43F',
              Icon: BatteryCharging,
            },
            {
              title: 'Offline-First Proof',
              desc: 'Drivers capture OTP and proof-of-delivery photos even without signal; queued updates replay cleanly when back online.',
              pill: 'Resilient Sync',
              color: '#7C5CFA',
              Icon: Lock,
            },
          ].map(({ title, desc, pill, color, Icon }) => (
            <div key={title} className="card" style={{ display: 'flex', flexDirection: 'column', justifyContent: 'space-between', padding: '1.65rem' }}>
              <div>
                <div style={{ display: 'flex', gap: 4, color: '#E8A317', marginBottom: '.85rem' }}>
                  {[0, 1, 2, 3, 4].map(i => <Check key={i} size={14} strokeWidth={3} />)}
                </div>
                <h3 style={{ fontSize: '1.22rem', fontWeight: 600, marginBottom: '.55rem' }}>{title}</h3>
                <p style={{ color: 'var(--muted)', fontSize: '.87rem', lineHeight: 1.6, marginBottom: '1.3rem' }}>{desc}</p>
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: '.65rem' }}>
                <span style={{ width: 32, height: 32, borderRadius: '50%', background: color, color: '#fff', display: 'inline-flex', alignItems: 'center', justifyContent: 'center' }}>
                  <Icon size={16} strokeWidth={2.2} />
                </span>
                <span style={{ fontSize: '.82rem', fontWeight: 700, color: 'var(--text)' }}>{pill}</span>
              </div>
            </div>
          ))}
        </div>
      </section>

      <footer style={{ background: 'var(--yellow)', padding: '1.15rem 2rem', marginTop: 'auto', borderTop: '1px solid rgba(26,27,37,0.08)' }}>
        <div style={{ maxWidth: 960, margin: '0 auto', display: 'flex', flexWrap: 'wrap', justifyContent: 'center', alignItems: 'center', gap: '2rem', fontSize: '.95rem', fontWeight: 700, color: 'var(--text)' }}>
          <span style={{ fontFamily: 'var(--font-display)', fontWeight: 600 }}>Built for EV Fleets</span>
          <span>240+ Drivers</span>
          <span>12 City Hubs</span>
          <span style={{ letterSpacing: '.6px' }}>WORKS OFFLINE &amp; LIVE</span>
        </div>
      </footer>
    </div>
  )
}
