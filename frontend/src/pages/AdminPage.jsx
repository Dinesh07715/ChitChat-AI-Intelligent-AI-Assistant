import { useEffect, useState } from 'react'
import { ShieldCheck, MessageSquare, Users, Zap } from 'lucide-react'
import api from '../services/api'

export default function AdminPage() {
  const [dashboard, setDashboard] = useState(null)
  const [users, setUsers] = useState([])

  useEffect(() => {
    Promise.all([api.get('/admin/dashboard'), api.get('/admin/users')]).then(([stats, list]) => {
      setDashboard(stats.data)
      setUsers(list.data)
    }).catch(() => {})
  }, [])

  return (
    <div className="page">
      <header className="page-header"><div><span className="eyebrow">ADMINISTRATION</span><h1>Platform overview</h1></div></header>
      <div className="stats-grid">
        <article className="stat-card"><span className="stat-icon blue"><Users size={20} /></span><div><small>Registered users</small><strong>{dashboard?.totalUsers ?? 0}</strong></div></article>
        <article className="stat-card"><span className="stat-icon purple"><MessageSquare size={20} /></span><div><small>Conversations</small><strong>{dashboard?.totalConversations ?? 0}</strong></div></article>
        <article className="stat-card"><span className="stat-icon green"><Zap size={20} /></span><div><small>AI requests</small><strong>{dashboard?.totalAiRequests ?? 0}</strong></div></article>
      </div>
      <section className="panel">
        <div className="panel-heading"><div><span className="eyebrow">USERS</span><h2>User management</h2></div><ShieldCheck size={20} /></div>
        <div className="user-table">
          {users.map(user => <div key={user.id}><span className="avatar">{user.name.charAt(0)}</span><span><strong>{user.name}</strong><small>{user.email}</small></span><span className="role-badge">{user.role}</span></div>)}
          {!users.length && <p className="empty-state">No registered users available.</p>}
        </div>
      </section>
    </div>
  )
}
