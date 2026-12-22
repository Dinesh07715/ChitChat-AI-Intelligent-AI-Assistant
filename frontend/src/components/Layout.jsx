import { NavLink, Outlet, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import {
  Bot, LayoutDashboard, MessageSquarePlus, Sparkles, Settings, LogOut,
  Menu, ShieldCheck, Search, PanelLeftClose, PanelLeftOpen, MoreHorizontal,
  Pencil, Trash2, Check, X,
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { useEffect, useState } from 'react'
import api from '../services/api'

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [params] = useSearchParams()
  const [mobileOpen, setMobileOpen] = useState(false)
  const [collapsed, setCollapsed] = useState(false)
  const [chats, setChats] = useState([])
  const [search, setSearch] = useState('')
  const [menuChat, setMenuChat] = useState('')
  const [renaming, setRenaming] = useState('')
  const [title, setTitle] = useState('')
  const [sidebarError, setSidebarError] = useState('')
  const activeChat = params.get('chat')

  const loadChats = async () => {
    try {
      const { data } = await api.get('/chats')
      setChats(data)
      setSidebarError('')
    } catch (error) {
      setSidebarError(error.response?.data?.message || 'Unable to load conversations.')
    }
  }

  useEffect(() => {
    let isActive = true
    api.get('/chats').then(({ data }) => {
      if (isActive) {
        setChats(data)
        setSidebarError('')
      }
    }).catch(error => {
      if (isActive) setSidebarError(error.response?.data?.message || 'Unable to load conversations.')
    })
    return () => { isActive = false }
  }, [location.pathname, location.search])

  useEffect(() => {
    const refresh = () => void loadChats()
    const toggle = () => {
      if (window.matchMedia('(max-width: 760px)').matches) setMobileOpen(open => !open)
      else setCollapsed(value => !value)
    }
    window.addEventListener('chitchat:chats-updated', refresh)
    window.addEventListener('chitchat:toggle-sidebar', toggle)
    return () => {
      window.removeEventListener('chitchat:chats-updated', refresh)
      window.removeEventListener('chitchat:toggle-sidebar', toggle)
    }
  }, [])

  const closeMobileNav = () => setMobileOpen(false)

  const signOut = () => {
    logout()
    navigate('/login')
  }

  const startChat = async () => {
    try {
      const { data } = await api.post('/chats', {})
      await loadChats()
      navigate(`/chat?chat=${data.id}`)
    } catch (error) {
      setSidebarError(error.response?.data?.message || 'Unable to start a new conversation.')
    }
  }

  const selectChat = (chat) => {
    navigate(`/chat?chat=${chat.id}`)
    closeMobileNav()
  }

  const saveRename = async (chatId) => {
    if (!title.trim()) return
    try {
      await api.put(`/chats/${chatId}`, { title: title.trim() })
      setRenaming('')
      setMenuChat('')
      await loadChats()
    } catch (error) {
      setSidebarError(error.response?.data?.message || 'Unable to rename conversation.')
    }
  }

  const deleteChat = async (chatId) => {
    if (!window.confirm('Delete this conversation? This action cannot be undone.')) return
    try {
      await api.delete(`/chats/${chatId}`)
      if (activeChat === chatId) {
        navigate('/chat')
      }
      setMenuChat('')
      await loadChats()
    } catch (error) {
      setSidebarError(error.response?.data?.message || 'Unable to delete conversation.')
    }
  }

  const filteredChats = chats.filter(chat => chat.title.toLowerCase().includes(search.toLowerCase()))

  return (
    <div className={`app-shell ${collapsed ? 'sidebar-collapsed' : ''}`}>
      {location.pathname !== '/chat' && (
        <button className="mobile-menu" onClick={() => setMobileOpen(true)} aria-label="Open navigation">
          <Menu size={19} />
        </button>
      )}
      {mobileOpen && <button className="sidebar-backdrop" onClick={() => setMobileOpen(false)} aria-label="Close navigation" />}
      <aside className={`sidebar ${mobileOpen ? 'open' : ''}`}>
        <div className="sidebar-topline">
          <button className="brand" onClick={() => { navigate('/chat'); closeMobileNav() }} aria-label="ChitChat AI home">
            <span className="brand-mark"><Bot size={19} /></span>
            <span className="brand-name">ChitChat <b>AI</b></span>
          </button>
          <button className="collapse-button" onClick={() => setCollapsed(value => !value)} aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}>
            {collapsed ? <PanelLeftOpen size={17} /> : <PanelLeftClose size={17} />}
          </button>
        </div>

        <button className="new-chat" onClick={() => { closeMobileNav(); void startChat() }} title="New chat">
          <MessageSquarePlus size={17} /><span>New chat</span>
        </button>

        <label className="history-search">
          <Search size={15} />
          <input aria-label="Search conversations" placeholder="Search conversations" value={search} onChange={event => setSearch(event.target.value)} />
          <kbd>/</kbd>
        </label>

        <div className="sidebar-section-label">RECENT</div>
        <div className="history-list">
          {filteredChats.map(chat => (
            <div className={`history-item ${chat.id === activeChat ? 'active' : ''}`} key={chat.id}>
              {renaming === chat.id ? (
                <form className="rename-form" onSubmit={event => { event.preventDefault(); void saveRename(chat.id) }}>
                  <input aria-label="Conversation name" value={title} autoFocus onChange={event => setTitle(event.target.value)} onKeyDown={event => { if (event.key === 'Escape') setRenaming('') }} />
                  <button type="submit" aria-label="Save name"><Check size={14} /></button>
                  <button type="button" aria-label="Cancel rename" onClick={() => setRenaming('')}><X size={14} /></button>
                </form>
              ) : (
                <>
                  <button className="history-title" onClick={() => selectChat(chat)} title={chat.title}>{chat.title}</button>
                  <button className="history-menu-trigger" onClick={() => setMenuChat(menuChat === chat.id ? '' : chat.id)} aria-label={`Actions for ${chat.title}`}><MoreHorizontal size={17} /></button>
                  {menuChat === chat.id && (
                    <div className="history-menu">
                      <button onClick={() => { setTitle(chat.title); setRenaming(chat.id); setMenuChat('') }}><Pencil size={14} /> Rename</button>
                      <button className="danger-action" onClick={() => void deleteChat(chat.id)}><Trash2 size={14} /> Delete</button>
                    </div>
                  )}
                </>
              )}
            </div>
          ))}
          {!filteredChats.length && <p className="history-empty">{search ? 'No matching conversations' : 'Your conversations will appear here'}</p>}
        </div>
        {sidebarError && <p className="sidebar-error">{sidebarError}</p>}

        <div className="sidebar-section-label nav-label">WORKSPACE</div>
        <nav className="nav-list">
            <NavLink to="/dashboard" title="Dashboard" onClick={closeMobileNav}><LayoutDashboard size={17} /><span>Dashboard</span></NavLink>
            <NavLink to="/tools" title="AI Tools" onClick={closeMobileNav}><Sparkles size={17} /><span>AI Tools</span></NavLink>
            {user?.role === 'ADMIN' && <NavLink to="/admin" title="Admin" onClick={closeMobileNav}><ShieldCheck size={17} /><span>Admin</span></NavLink>}
        </nav>

        <div className="sidebar-footer">
          <NavLink className="settings-link" to="/settings" onClick={closeMobileNav}><Settings size={17} /><span>Settings</span></NavLink>
          <div className="profile-row">
            <span className="avatar">{user?.name?.charAt(0)?.toUpperCase() || 'U'}</span>
            <span className="profile-copy"><strong>{user?.name}</strong><small>{user?.email}</small></span>
            <button className="logout-button" onClick={signOut} aria-label="Log out" title="Log out"><LogOut size={16} /></button>
          </div>
        </div>
      </aside>
      <main className="main-content"><Outlet /></main>
    </div>
  )
}
