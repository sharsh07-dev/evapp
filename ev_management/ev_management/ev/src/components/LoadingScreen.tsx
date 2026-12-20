import { Zap } from 'lucide-react'
import { useDataStore } from '@/store/dataStore'

export default function LoadingScreen() {
  const { loadProgress, loadStatus } = useDataStore()
  return (
    <div className="loading-screen">
      <div style={{ width: 56, height: 56, borderRadius: '50%', background: 'var(--yellow)', border: '2px solid var(--text)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <Zap size={24} strokeWidth={2.2} color="#1A1B25" />
      </div>
      <div className="loading-logo">
        Volt<span className="script-accent">Fleet</span>
      </div>
      <p style={{ color: 'var(--muted)', fontSize: '.92rem' }}>Loading EV Fleet Telemetry &amp; Firebase Sync</p>
      <div className="loading-bar-track">
        <div className="loading-bar-fill" style={{ width: `${loadProgress}%` }} />
      </div>
      <div className="loading-status">{loadStatus}</div>
    </div>
  )
}
