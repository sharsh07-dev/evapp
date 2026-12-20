import { Outlet, NavLink, useNavigate } from 'react-router-dom'
import {
  Activity,
  BatteryCharging,
  Car,
  FileText,
  LayoutDashboard,
  Users,
  Wallet,
  Zap,
} from 'lucide-react'
import { useAuthStore } from '@/store/authStore'
import { useDataStore } from '@/store/dataStore'

const NAV = [
  { to: 'dashboard', Icon: LayoutDashboard, label: 'Dashboard' },
  { to: 'fleet',     Icon: Car,             label: 'Fleet Overview' },
  { to: 'drivers',   Icon: Users,           label: 'My Drivers' },
  { to: 'battery',   Icon: BatteryCharging, label: 'Battery Health' },
  { to: 'behavior',  Icon: Activity,        label: 'Behaviour' },
  { to: 'cost',      Icon: Wallet,          label: 'Cost Analysis' },
  { to: 'reports',   Icon: FileText,        label: 'Reports' },
]

export default function ManagerLayout() {
  const { user, logout } = useAuthStore()
  const { liveLocations, liveAlerts } = useDataStore()
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  const liveCount = Object.keys(liveLocations || {}).length

  return (
    <div className="shell-root">
      <header className="yf-navbar">
        <div className="yf-brand">
          <div className="yf-brand-mark"><Zap size={17} strokeWidth={2.3} /></div>
          <span>VoltFleet</span>
        </div>

        <nav className="yf-nav-links">
          <NavLink to="/manager/dashboard" className={({ isActive }) => `yf-nav-link${isActive ? ' active' : ''}`}>
            <span className="yf-nav-dot" /> Dashboard
          </NavLink>
          <NavLink to="/manager/fleet" className={({ isActive }) => `yf-nav-link${isActive ? ' active' : ''}`}>
            Fleet
          </NavLink>
          <NavLink to="/manager/drivers" className={({ isActive }) => `yf-nav-link${isActive ? ' active' : ''}`}>
            Drivers
          </NavLink>
          <NavLink to="/manager/battery" className={({ isActive }) => `yf-nav-link${isActive ? ' active' : ''}`}>
            Battery
          </NavLink>
          <NavLink to="/manager/reports" className={({ isActive }) => `yf-nav-link${isActive ? ' active' : ''}`}>
            Reports
          </NavLink>
        </nav>

        <div style={{ display: 'flex', alignItems: 'center', gap: '.7rem' }}>
          <div className="yf-pill">
            <span style={{ width: 8, height: 8, borderRadius: '50%', background: 'var(--leaf)' }} />
            <span>evseva-3f25f · {liveCount} live</span>
            {liveAlerts.length > 0 && <span style={{ color: 'var(--danger)', fontWeight: 800 }}>· {liveAlerts.length} alerts</span>}
          </div>
          <button className="yf-cta-outline" onClick={handleLogout}>Logout</button>
        </div>
      </header>

      <div className="app-layout">
        <aside className="sidebar">
          <nav className="sidebar-nav">
            <div className="nav-label">Management</div>
            {NAV.map(({ to, Icon, label }) => (
              <NavLink
                key={to}
                to={`/manager/${to}`}
                className={({ isActive }) => `nav-item${isActive ? ' active' : ''}`}
              >
                <Icon size={17} strokeWidth={2} />
                <span>{label}</span>
              </NavLink>
            ))}
          </nav>
          <div className="sidebar-footer">
            <div className="user-chip">
              <div className="avatar">{(user?.name || 'M')[0]}</div>
              <div>
                <div className="name">{user?.name}</div>
                <div className="role-lbl">Fleet Manager</div>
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
