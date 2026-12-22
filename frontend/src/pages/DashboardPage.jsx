import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { ArrowRight, MessageSquare, Sparkles, Zap } from 'lucide-react'
import api from '../services/api'
import { useAuth } from '../context/AuthContext'

export default function DashboardPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [chats, setChats] = useState(null)
  const [usage, setUsage] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    let isActive = true
    const loadDashboard = async () => {
      try {
        const [chatResponse, usageResponse] = await Promise.all([api.get('/chats'), api.get('/usage/me')])
        if (isActive) {
          setChats(chatResponse.data)
          setUsage(usageResponse.data)
        }
      } catch (requestError) {
        if (isActive) setError(requestError.response?.data?.message || 'Unable to load dashboard data.')
      }
    }
    void loadDashboard()
    return () => { isActive = false }
  }, [])

  return (
    <div className="page">
      <header className="page-header">
        <div><span className="eyebrow">OVERVIEW</span><h1>Good to see you, {user?.name?.split(' ')[0]}.</h1></div>
        <button className="primary-button small" onClick={() => navigate('/chat')}>New conversation <ArrowRight size={16} /></button>
      </header>
      <div className="stats-grid">
        <article className="stat-card"><span className="stat-icon blue"><MessageSquare size={20} /></span><div><small>Total conversations</small><strong>{chats?.length ?? '—'}</strong></div></article>
        <article className="stat-card"><span className="stat-icon purple"><Zap size={20} /></span><div><small>AI requests</small><strong>{usage?.totalRequests ?? '—'}</strong></div></article>
        <article className="stat-card"><span className="stat-icon green"><Sparkles size={20} /></span><div><small>AI tools available</small><strong>6</strong></div></article>
      </div>
      {error && <div className="form-error">{error}</div>}
      <section className="panel">
        <div className="panel-heading"><div><span className="eyebrow">RECENT</span><h2>Recent conversations</h2></div><button onClick={() => navigate('/chat')}>View all</button></div>
        <div className="conversation-table">
          {chats?.slice(0, 5).map(chat => (
            <button key={chat.id} onClick={() => navigate(`/chat?chat=${chat.id}`)}>
              <span className="table-icon"><MessageSquare size={17} /></span>
              <span><strong>{chat.title}</strong><small>{new Date(chat.updatedAt).toLocaleString()}</small></span>
              <ArrowRight size={16} />
            </button>
          ))}
          {chats?.length === 0 && <p className="empty-state">No conversations yet. Start your first chat.</p>}
        </div>
      </section>
    </div>
  )
}
