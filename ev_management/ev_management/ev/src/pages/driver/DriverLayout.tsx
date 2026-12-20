import { Outlet, NavLink, useNavigate } from 'react-router-dom'
import { Activity, Car, LayoutDashboard, Route, Zap } from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import { useDataStore } from '@/store/dataStore'

const NAV = [
  { to: 'dashboard',   Icon: LayoutDashboard, label: 'Dashboard' },
  { to: 'trips',       Icon: Route,           label: 'My Trips' },
  { to: 'vehicle',     Icon: Car,             label: 'My Vehicle' },
  { to: 'performance', Icon: Activity,        label: 'Performance' },
]

export default function DriverLayout() {
  const { user, logout } = useAuthStore()
  const { liveAssignments } = useDataStore()
  const navigate = useNavigate()
  const handleLogout = () => { logout(); navigate('/login') }

  return (
    <div className="shell-root">
      <header className="yf-navbar">
        <div className="yf-brand">
          <div className="yf-brand-mark"><Zap size={17} strokeWidth={2.3} /></div>
          <span>VoltFleet</span>
        </div>

        <nav className="yf-nav-links">
          {NAV.map(n => (
            <NavLink key={n.to} to={`/driver/${n.to}`} className={({ isActive }) => `yf-nav-link${isActive ? ' active' : ''}`}>
              {n.to === 'dashboard' && <span className="yf-nav-dot" />}
              {n.label}
            </NavLink>
          ))}
        </nav>

        <div style={{ display: 'flex', alignItems: 'center', gap: '.7rem' }}>
          <div className="yf-pill">
            <span style={{ width: 8, height: 8, borderRadius: '50%', background: 'var(--leaf)' }} />
            <span>{user?.id || 'Driver'} · {liveAssignments.length} synced</span>
          </div>
          <button className="yf-cta-outline" onClick={handleLogout}>Logout</button>
        </div>
      </header>

      <div className="app-layout">
        <aside className="sidebar">
          <nav className="sidebar-nav">
            <div className="nav-label">Driver Portal</div>
            {NAV.map(({ to, Icon, label }) => (
              <NavLink
                key={to}
                to={`/driver/${to}`}
                className={({ isActive }) => `nav-item${isActive ? ' active' : ''}`}
              >
                <Icon size={17} strokeWidth={2} />
                <span>{label}</span>
              </NavLink>
            ))}
          </nav>
          <div className="sidebar-footer">
            <div className="user-chip">
              <div className="avatar" style={{ background: 'var(--primary)' }}>
                {(user?.name || 'D')[0]}
              </div>
              <div>
                <div className="name">{user?.name}</div>
                <div className="role-lbl">Fleet Driver</div>
              </div>
            </div>
            <button className="btn-logout" onClick={handleLogout}>Logout</button>
          </div>
        </aside>
        <div className="main-content">
          <Outlet />
        </div>
      </div>
    </div>
  )
}
