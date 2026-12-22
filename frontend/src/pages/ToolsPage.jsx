import { useState } from 'react'
import { Code2, Copy, GraduationCap, Languages, Mail, LoaderCircle, Sparkles, Text } from 'lucide-react'
import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import api from '../services/api'

const tools = [
  { id: 'code', name: 'Code Generator', description: 'Build and explain code.', icon: Code2, placeholder: 'Create a React hook that...' },
  { id: 'summarize', name: 'Text Summarizer', description: 'Turn text into clear summaries.', icon: Text, placeholder: 'Paste text to summarize...' },
  { id: 'interview', name: 'Interview Prep', description: 'Practice questions and answers.', icon: GraduationCap, placeholder: 'Prepare me for a backend engineer interview...' },
  { id: 'email', name: 'Email Generator', description: 'Write polished emails quickly.', icon: Mail, placeholder: 'Write a follow-up email for...' },
  { id: 'translate', name: 'Translation Assistant', description: 'Translate with natural tone.', icon: Languages, placeholder: 'Translate this to Spanish...' },
  { id: 'study', name: 'Study Assistant', description: 'Create guides and practice.', icon: GraduationCap, placeholder: 'Create a study guide for...' },
]

export default function ToolsPage() {
  const [active, setActive] = useState(tools[0])
  const ActiveIcon = active.icon
  const [prompt, setPrompt] = useState('')
  const [context, setContext] = useState('')
  const [result, setResult] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const generate = async () => {
    if (!prompt.trim()) return
    setLoading(true)
    setError('')
    try {
      const { data } = await api.post(`/ai/${active.id}`, { prompt, context })
      setResult(data.response)
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to generate a response.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="page">
      <header className="page-header"><div><span className="eyebrow">WORKSPACE</span><h1>AI Tools</h1></div></header>
      <div className="tools-layout">
        <aside className="tool-list">
          {tools.map(tool => {
            const Icon = tool.icon
            return <button className={active.id === tool.id ? 'active' : ''} key={tool.id} onClick={() => { setActive(tool); setResult(''); setError('') }}>
              <span><Icon size={18} /></span><div><strong>{tool.name}</strong><small>{tool.description}</small></div>
            </button>
          })}
        </aside>
        <section className="tool-workbench">
          <div className="tool-heading"><span><ActiveIcon size={20} /></span><div><h2>{active.name}</h2><p>{active.description}</p></div></div>
          <label className="field-label">Prompt<textarea rows={5} value={prompt} onChange={e => setPrompt(e.target.value)} placeholder={active.placeholder} /></label>
          <label className="field-label">Optional context<textarea rows={3} value={context} onChange={e => setContext(e.target.value)} placeholder="Add supporting text or requirements..." /></label>
          <button className="primary-button generate" onClick={generate} disabled={!prompt.trim() || loading}>
            {loading ? <LoaderCircle className="spin" size={17} /> : <Sparkles size={17} />} {loading ? 'Generating...' : 'Generate'}
          </button>
          {error && <div className="form-error">{error}</div>}
          {result && <div className="tool-result"><div className="result-heading"><strong>Result</strong><button onClick={() => navigator.clipboard.writeText(result)}><Copy size={14} /> Copy</button></div><ReactMarkdown remarkPlugins={[remarkGfm]}>{result}</ReactMarkdown></div>}
        </section>
      </div>
    </div>
  )
}
