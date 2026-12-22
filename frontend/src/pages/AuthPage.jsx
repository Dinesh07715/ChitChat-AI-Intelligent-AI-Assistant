import { useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { Bot, LockKeyhole, Mail, User } from 'lucide-react'
import { useAuth } from '../context/AuthContext'

export default function AuthPage({ mode = 'login' }) {
  const { user, login, register } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const isRegister = mode === 'register'

  if (user) return <Navigate to="/dashboard" replace />

  const submit = async (event) => {
    event.preventDefault()
    setLoading(true)
    setError('')
    try {
      if (isRegister) await register(form.name, form.email, form.password)
      else await login(form.email, form.password)
      navigate('/dashboard')
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to authenticate.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-page">
      <section className="auth-visual">
        <div className="auth-brand"><span className="brand-mark"><Bot size={22} /></span> ChitChat <b>AI</b></div>
        <div className="auth-art">
          <div className="orb orb-one" /><div className="orb orb-two" />
          <div className="preview-card">
            <span className="preview-label">AI Assistant</span>
            <h2>Ideas, answers, and workflows — all in one place.</h2>
            <div className="preview-line" /><div className="preview-line short" />
          </div>
        </div>
      </section>
      <section className="auth-form-wrap">
        <form className="auth-form" onSubmit={submit}>
          <div className="auth-heading">
            <span className="eyebrow">WELCOME TO CHITCHAT</span>
            <h1>{isRegister ? 'Create your account' : 'Welcome back'}</h1>
            <p>{isRegister ? 'Start building with your intelligent assistant.' : 'Sign in to continue to your workspace.'}</p>
          </div>
          {isRegister && (
            <label><span>Name</span><div className="input-with-icon"><User size={17} /><input required minLength={2} placeholder="Alex Morgan" value={form.name} onChange={e => setForm({...form, name: e.target.value})} /></div></label>
          )}
          <label><span>Email address</span><div className="input-with-icon"><Mail size={17} /><input required type="email" placeholder="you@example.com" value={form.email} onChange={e => setForm({...form, email: e.target.value})} /></div></label>
          <label><span>Password</span><div className="input-with-icon"><LockKeyhole size={17} /><input required minLength={8} type="password" placeholder="At least 8 characters" value={form.password} onChange={e => setForm({...form, password: e.target.value})} /></div></label>
          {error && <div className="form-error">{error}</div>}
          <button className="primary-button" disabled={loading}>{loading ? 'Please wait...' : isRegister ? 'Create account' : 'Sign in'}</button>
          <p className="auth-switch">
            {isRegister ? 'Already have an account?' : 'New to ChitChat?'}{' '}
            <button type="button" onClick={() => navigate(isRegister ? '/login' : '/register')}>
              {isRegister ? 'Sign in' : 'Create account'}
            </button>
          </p>
        </form>
      </section>
    </div>
  )
}
