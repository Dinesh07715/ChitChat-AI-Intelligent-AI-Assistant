import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import api from '../services/api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem('chitchat_user'))
    } catch {
      return null
    }
  })

  useEffect(() => {
    const clearUser = () => setUser(null)
    window.addEventListener('chitchat:unauthorized', clearUser)

    const token = localStorage.getItem('chitchat_token')
    if (token) {
      api.get('/auth/me').then(({ data }) => {
        localStorage.setItem('chitchat_user', JSON.stringify(data))
        setUser(data)
      }).catch((error) => {
        if (error.response?.status === 401) {
          localStorage.removeItem('chitchat_token')
          localStorage.removeItem('chitchat_user')
          setUser(null)
        }
      })
    }

    return () => window.removeEventListener('chitchat:unauthorized', clearUser)
  }, [])

  const login = async (email, password) => {
    const { data } = await api.post('/auth/login', { email, password })
    localStorage.setItem('chitchat_token', data.token)
    localStorage.setItem('chitchat_user', JSON.stringify(data.user))
    setUser(data.user)
  }

  const register = async (name, email, password) => {
    const { data } = await api.post('/auth/register', { name, email, password })
    localStorage.setItem('chitchat_token', data.token)
    localStorage.setItem('chitchat_user', JSON.stringify(data.user))
    setUser(data.user)
  }

  const logout = () => {
    localStorage.removeItem('chitchat_token')
    localStorage.removeItem('chitchat_user')
    setUser(null)
  }

  const value = useMemo(() => ({ user, login, register, logout }), [user])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}
