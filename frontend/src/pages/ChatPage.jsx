import { useEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  ArrowUp, ArrowUpRight, BookOpen, Bot, Check, Code2, Copy, FileText, LoaderCircle,
  Menu, MessageSquarePlus, Paperclip, RefreshCw, Sparkles, Wrench,
} from 'lucide-react'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import rehypeHighlight from 'rehype-highlight'
import 'highlight.js/styles/github-dark.css'
import api from '../services/api'

const suggestions = [
  { title: 'Learn Programming', description: 'Break down any concept into clear, practical steps.', icon: BookOpen, prompt: 'Teach me the fundamentals of programming in a clear, beginner-friendly way.' },
  { title: 'Generate Code', description: 'Turn an idea into clean, useful code.', icon: Code2, prompt: 'Help me generate code for ' },
  { title: 'Debug & Fix Errors', description: 'Understand what went wrong and how to fix it.', icon: Wrench, prompt: 'Help me debug this issue: ' },
  { title: 'Write & Create', description: 'Shape a first draft, story, plan or fresh idea.', icon: Sparkles, prompt: 'Help me write ' },
]

function CodeBlock({ children }) {
  const [copied, setCopied] = useState(false)
  const code = children?.props?.children
  if (typeof code !== 'string') return <pre>{children}</pre>

  const copyCode = async () => {
    await navigator.clipboard.writeText(code)
    setCopied(true)
    window.setTimeout(() => setCopied(false), 1600)
  }

  return (
    <div className="code-block">
      <div className="code-toolbar">
        <span>{children.props.className?.replace('language-', '') || 'Code'}</span>
        <button onClick={() => void copyCode()}><Copy size={13} /> {copied ? 'Copied' : 'Copy code'}</button>
      </div>
      <pre>{children}</pre>
    </div>
  )
}

export default function ChatPage() {
  const [params, setParams] = useSearchParams()
  const [chats, setChats] = useState([])
  const activeChat = params.get('chat')
  const [messages, setMessages] = useState([])
  const [prompt, setPrompt] = useState('')
  const [loading, setLoading] = useState(false)
  const [uploading, setUploading] = useState(false)
  const [document, setDocument] = useState(null)
  const [error, setError] = useState('')
  const [failedPrompt, setFailedPrompt] = useState('')
  const [copiedMessage, setCopiedMessage] = useState('')
  const endRef = useRef(null)
  const inputRef = useRef(null)

  const loadChats = async () => {
    const { data } = await api.get('/chats')
    setChats(data)
    window.dispatchEvent(new Event('chitchat:chats-updated'))
  }

  useEffect(() => {
    let isActive = true
    const fetchChats = async () => {
      try {
        const { data } = await api.get('/chats')
        if (isActive) setChats(data)
      } catch (requestError) {
        if (isActive) setError(requestError.response?.data?.message || 'Unable to load conversations.')
      }
    }
    void fetchChats()
    return () => { isActive = false }
  }, [])

  useEffect(() => {
    let isActive = true
    const fetchMessages = async () => {
      if (!activeChat) {
        setMessages([])
        return
      }
      try {
        const { data } = await api.get(`/chats/${activeChat}/messages`)
        if (isActive) {
          setMessages(data)
          setError('')
        }
      } catch (requestError) {
        if (isActive) {
          setMessages([])
          setError(requestError.response?.data?.message || 'Unable to load this conversation.')
        }
      }
    }
    void fetchMessages()
    return () => { isActive = false }
  }, [activeChat])

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, loading])

  useEffect(() => {
    if (inputRef.current) {
      inputRef.current.style.height = 'auto'
      inputRef.current.style.height = `${Math.min(inputRef.current.scrollHeight, 180)}px`
    }
  }, [prompt])

  const createChat = async () => {
    setError('')
    try {
      const { data } = await api.post('/chats', {})
      await loadChats()
      setParams({ chat: data.id })
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Unable to start a new conversation.')
    }
  }

  const uploadDocument = async (event) => {
    const file = event.target.files?.[0]
    if (!file) return
    if (file.size > 10 * 1024 * 1024) {
      setError('This file is larger than the 10 MB upload limit.')
      event.target.value = ''
      return
    }
    const form = new FormData()
    form.append('file', file)
    setUploading(true)
    setError('')
    try {
      const { data } = await api.post('/files/upload', form)
      setDocument({ ...data, name: file.name })
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Unable to upload this document. Please try again.')
    } finally {
      setUploading(false)
      event.target.value = ''
    }
  }

  const send = async (text = prompt, { retry = false } = {}) => {
    if (!text.trim() || loading || uploading) return
    setError('')
    let chatId = activeChat
    try {
      if (!chatId) {
        const { data } = await api.post('/chats', { title: text.slice(0, 48) })
        chatId = data.id
        setParams({ chat: chatId })
        await loadChats()
      }
      const alreadyAdded = retry && messages.at(-1)?.senderType === 'USER' && messages.at(-1)?.content === text
      if (!alreadyAdded) setMessages(previous => [...previous, { senderType: 'USER', content: text, createdAt: new Date().toISOString() }])
      setPrompt('')
      setFailedPrompt('')
      setLoading(true)
      const { data } = await api.post(`/chats/${chatId}/messages`, {
        content: text,
        documentId: document?.documentId,
      })
      setMessages(previous => [...previous, data])
      await loadChats()
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'ChitChat could not finish that response. Please try again.')
      setPrompt(text)
      setFailedPrompt(text)
    } finally {
      setLoading(false)
    }
  }

  const regenerate = async () => {
    if (!activeChat || loading) return
    setError('')
    setLoading(true)
    try {
      const { data } = await api.post(`/chats/${activeChat}/regenerate`)
      setMessages(previous => [...previous, data])
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Unable to regenerate the response. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  const copyResponse = async (id, content) => {
    await navigator.clipboard.writeText(content)
    setCopiedMessage(id)
    window.setTimeout(() => setCopiedMessage(''), 1600)
  }

  const activeTitle = chats.find(chat => chat.id === activeChat)?.title || 'New conversation'

  return (
    <section className="chat-workspace">
      <header className="chat-header">
        <button className="header-icon" onClick={() => window.dispatchEvent(new Event('chitchat:toggle-sidebar'))} aria-label="Toggle sidebar">
          <Menu size={18} />
        </button>
        <div className="chat-title-wrap">
          <h1>{activeTitle}</h1>
          <span className="model-indicator"><span className="status-dot" /> Gemini</span>
        </div>
        <button className="header-new-chat" onClick={() => void createChat()} title="Start a new conversation" aria-label="Start a new conversation"><MessageSquarePlus size={17} /></button>
      </header>

      <div className="conversation-scroll">
        {!activeChat ? (
          <div className="welcome">
            <div className="welcome-mark"><Bot size={23} /></div>
            <span className="welcome-kicker">YOUR AI WORKSPACE</span>
            <h2>Your Ideas. Your AI.<br />Your Workspace.</h2>
            <p>Ask anything, explore ideas, write code and get things done with ChitChat AI.</p>
            <div className="prompt-grid">
              {suggestions.map(({ title, description, icon: Icon, prompt: suggestionPrompt }) => (
                <button className="suggestion-card" key={title} onClick={() => { setPrompt(suggestionPrompt); inputRef.current?.focus() }}>
                  <span className="suggestion-icon"><Icon size={18} /></span>
                  <span className="suggestion-copy"><strong>{title}</strong><small>{description}</small></span>
                  <span className="suggestion-arrow"><ArrowUpRight size={14} /></span>
                </button>
              ))}
            </div>
          </div>
        ) : (
          <div className="message-list">
            {messages.map((message, index) => {
              const isAssistant = message.senderType === 'AI'
              const messageId = message.id || `message-${index}`
              return (
                <article className={`message ${isAssistant ? 'assistant' : 'user'}`} key={messageId}>
                  <div className={`message-avatar ${isAssistant ? 'assistant-avatar' : ''}`}>{isAssistant ? <Sparkles size={16} /> : 'You'}</div>
                  <div className="message-content">
                    <div className="message-author">{isAssistant ? 'ChitChat AI' : 'You'}{isAssistant && <span>Gemini</span>}</div>
                    <div className="message-body">
                      {isAssistant ? (
                        <ReactMarkdown remarkPlugins={[remarkGfm]} rehypePlugins={[rehypeHighlight]} components={{ pre: CodeBlock }}>{message.content}</ReactMarkdown>
                      ) : <p>{message.content}</p>}
                    </div>
                    {isAssistant && (
                      <div className="message-actions">
                        <button onClick={() => void copyResponse(messageId, message.content)}>{copiedMessage === messageId ? <Check size={14} /> : <Copy size={14} />}{copiedMessage === messageId ? 'Copied' : 'Copy'}</button>
                        <button onClick={() => void regenerate()}><RefreshCw size={14} /> Regenerate</button>
                      </div>
                    )}
                  </div>
                </article>
              )
            })}
            {loading && <div className="message assistant"><div className="message-avatar assistant-avatar"><Sparkles size={16} /></div><div className="message-content"><div className="message-author">ChitChat AI</div><div className="typing"><LoaderCircle className="spin" size={16} /><span>Thinking through your request...</span></div></div></div>}
            <div ref={endRef} />
          </div>
        )}
      </div>

      {error && (
        <div className="chat-error">
          <span>{error}</span>
          {failedPrompt && <button onClick={() => void send(failedPrompt, { retry: true })}><RefreshCw size={14} /> Retry</button>}
        </div>
      )}
      {document && <div className="document-chip"><FileText size={14} /><span>{document.name}</span><button onClick={() => setDocument(null)} aria-label="Remove attachment">×</button></div>}
      <div className="composer-wrap">
        <div className={`composer ${loading ? 'is-loading' : ''}`}>
          <label className="attach-button" title="Attach PDF or TXT" aria-label="Attach PDF or TXT">
            <Paperclip size={18} /><input type="file" accept=".pdf,.txt" disabled={uploading} onChange={uploadDocument} />
          </label>
          <textarea
            ref={inputRef}
            rows={1}
            placeholder="Message ChitChat AI..."
            value={prompt}
            disabled={loading}
            onChange={event => setPrompt(event.target.value)}
            onKeyDown={event => {
              if (event.key === 'Enter' && !event.shiftKey) { event.preventDefault(); void send() }
            }}
          />
          <button className="send-button" aria-label="Send message" disabled={!prompt.trim() || loading || uploading} onClick={() => void send()}>
            {loading ? <LoaderCircle className="spin" size={17} /> : <ArrowUp size={18} />}
          </button>
        </div>
        {uploading && <div className="composer-note">Uploading document…</div>}
        <div className="composer-note">AI can make mistakes. Verify important information.</div>
      </div>
    </section>
  )
}
