import { useAuth } from '../context/AuthContext'

export default function SettingsPage() {
  const { user } = useAuth()
  return (
    <div className="page">
      <header className="page-header"><div><span className="eyebrow">ACCOUNT</span><h1>Profile & settings</h1></div></header>
      <section className="panel settings-panel">
        <div className="settings-profile"><span className="avatar large">{user?.name?.charAt(0)?.toUpperCase()}</span><div><h2>{user?.name}</h2><p>{user?.email}</p></div></div>
        <div className="settings-row"><div><strong>Account role</strong><small>Your current workspace permission level.</small></div><span className="role-badge">{user?.role}</span></div>
        <div className="settings-row"><div><strong>Theme preference</strong><small>Switch with the sun or moon button in the sidebar.</small></div></div>
      </section>
    </div>
  )
}
