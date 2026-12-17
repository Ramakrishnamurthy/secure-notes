import { useEffect, useMemo, useState } from 'react'
import './App.css'

function App() {
  const [isRegister, setIsRegister] = useState(false)
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [token, setToken] = useState(localStorage.getItem('accessToken'))
  const [notes, setNotes] = useState([])
  const [key, setKey] = useState('')
  const [value, setValue] = useState('')
  const [editingId, setEditingId] = useState(null)
  const [message, setMessage] = useState('')
  const [loading, setLoading] = useState(false)
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [search, setSearch] = useState('')
  const [sort, setSort] = useState('newest')

  useEffect(() => {
    if (!token) return

    async function loadNotes() {
      try {
        const response = await fetch(`/api/notes?page=${page}&size=6`, {
          headers: { Authorization: `Bearer ${token}` },
        })
        if (response.status === 401) {
          logout()
          return
        }
        if (!response.ok) throw new Error('Unable to load notes')
        const data = await response.json()
        setNotes(data.content || [])
        setTotalPages(Number(data.page?.totalPages ?? data.totalPages ?? 0))
      } catch (error) {
        setMessage(error.message)
      }
    }
    loadNotes()
  }, [token, page])

  async function handleAuth(e) {
    e.preventDefault()
    setLoading(true)
    setMessage('')
    try {
      const response = await fetch(
        isRegister ? '/api/auth/register' : '/api/auth/login',
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ email, password }),
        },
      )
      const data = await response.json()
      if (!response.ok) throw new Error(data.message || 'Request failed')
      if (isRegister) {
        setIsRegister(false)
        setMessage('Your account is ready. Welcome aboard!')
      } else {
        localStorage.setItem('accessToken', data.accessToken)
        setToken(data.accessToken)
      }
    } catch (error) {
      setMessage(error.message)
    } finally {
      setLoading(false)
    }
  }

  async function saveNote(e) {
    e.preventDefault()
    setLoading(true)
    setMessage('')
    const wasEditing = Boolean(editingId)
    const currentId = editingId
    try {
      const response = await fetch(
        wasEditing ? `/api/notes/${currentId}` : '/api/notes',
        {
          method: wasEditing ? 'PUT' : 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({ key, value }),
        },
      )
      const data = await response.json()
      if (!response.ok) throw new Error(data.message || 'Unable to save note')

      setMessage(wasEditing ? 'Your changes are saved ✨' : 'A new thought, safely kept ✨')
      cancelEdit()
      if (!wasEditing) {
        if (page !== 0) setPage(0)
        else setNotes(current => [data, ...current].slice(0, 6))
      } else {
        setNotes(current => current.map(note => note.id === currentId ? data : note))
      }
    } catch (error) {
      setMessage(error.message)
    } finally {
      setLoading(false)
    }
  }

  async function deleteNote(id) {
    if (!window.confirm('Would you like to remove this note?')) return
    try {
      const response = await fetch(`/api/notes/${id}`, {
        method: 'DELETE',
        headers: { Authorization: `Bearer ${token}` },
      })
      if (!response.ok) throw new Error('Unable to delete note')
      setMessage('Note removed.')
      if (editingId === id) cancelEdit()
      if (notes.length === 1 && page > 0) setPage(p => p - 1)
      else setNotes(current => current.filter(note => note.id !== id))
    } catch (error) {
      setMessage(error.message)
    }
  }

  function editNote(note) {
    setEditingId(note.id)
    setKey(note.key)
    setValue(note.value)
    setMessage('')
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  function cancelEdit() {
    setEditingId(null)
    setKey('')
    setValue('')
  }

  function logout() {
    localStorage.removeItem('accessToken')
    setToken(null)
    setNotes([])
    setPage(0)
    cancelEdit()
    setMessage('')
  }

  const visibleNotes = useMemo(() => {
    const filtered = notes.filter(note =>
      `${note.key} ${note.value}`.toLowerCase().includes(search.toLowerCase())
    )
    if (sort === 'title') return [...filtered].sort((a, b) => a.key.localeCompare(b.key))
    return filtered
  }, [notes, search, sort])

  if (!token) {
    return (
      <div className="auth-page">
        <div className="auth-sun">☀</div>
        <div className="auth-card">
          <div className="brand-mark">S</div>
          <p className="eyebrow">A LITTLE SPACE FOR YOU</p>
          <h1>Secure Notes<span>.</span></h1>
          <p className="muted">A home for your thoughts, big and small.</p>
          <div className="auth-divider" />
          <h2>{isRegister ? 'Let us get you started' : 'Lovely to see you again!'}</h2>
          <form onSubmit={handleAuth}>
            <label>Email address</label>
            <input type="email" placeholder="you@example.com"
              value={email} onChange={e => setEmail(e.target.value)} required />
            <label>Password</label>
            <input type="password" placeholder="At least 8 characters"
              value={password} onChange={e => setPassword(e.target.value)} required />
            <button className="primary-btn auth-submit" disabled={loading}>
              {loading ? 'One moment...' : isRegister ? 'Create my space →' : 'Come on in →'}
            </button>
          </form>
          {message && <p className="status-message">{message}</p>}
          <p className="switch-auth">
            {isRegister ? 'Already have a space?' : 'New around here?'}
            <button className="text-btn" onClick={() => {
              setIsRegister(!isRegister)
              setMessage('')
            }}>{isRegister ? 'Sign in' : 'Join us'}</button>
          </p>
          <p className="auth-footnote">A quiet corner of the internet, just for you.</p>
        </div>
      </div>
    )
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#"><span className="brand-mark small">S</span> secure notes<span>.</span></a>
        <div className="header-right">
          <span className="secure-label"><span className="status-dot" /> Your private little space</span>
          <button className="logout-btn" onClick={logout}>Sign out ↗</button>
        </div>
      </header>

      <main className="main-content">
        <section className="welcome">
          <div>
            <p className="eyebrow">A NEW DAY, A FRESH PAGE <span className="sun-mini">✳</span></p>
            <h1>Hello, <span>thinker.</span></h1>
            <p className="muted">Whatever is on your mind, there's room for it here.</p>
          </div>
          <div className="welcome-art" aria-hidden="true">
            <span className="art-sun">☀</span>
            <span className="art-sparkle">✦</span>
            <span className="art-flower">✿</span>
            <span className="art-cloud">☁</span>
          </div>
        </section>

        <section className="editor-card" id="note-editor">
          <div className="section-heading">
            <div>
              <p className="eyebrow">{editingId ? 'A LITTLE POLISH' : 'PUT IT INTO WORDS'}</p>
              <h2>{editingId ? 'Revisit this thought' : 'What’s on your mind?'}</h2>
              <p className="muted editor-subtitle">No perfect words needed. Just start.</p>
            </div>
            <span className="editor-icon">✎</span>
          </div>
          <form onSubmit={saveNote}>
            <label>Give it a name</label>
            <input className="title-input" placeholder="A thought, an idea, a little reminder..."
              value={key} onChange={e => setKey(e.target.value)}
              required maxLength={200} />
            <label>Let your thoughts flow</label>
            <textarea placeholder="This is your space. Write whatever comes to mind..."
              value={value} onChange={e => setValue(e.target.value)}
              required maxLength={10000} rows={5}
              onInput={e => {
                e.target.style.height = 'auto'
                e.target.style.height = `${e.target.scrollHeight}px`
              }} />
            <div className="editor-footer">
              <span className="muted character-count">{value.length.toLocaleString()} / 10,000 <span>· take your time</span></span>
              <div className="form-actions">
                {editingId && <button type="button" className="secondary-btn" onClick={cancelEdit}>Never mind</button>}
                <button className="primary-btn save-btn" disabled={loading}>
                  {loading ? 'Saving...' : editingId ? 'Save my changes ✨' : 'Keep this thought ✨'}
                </button>
              </div>
            </div>
          </form>
          {message && <p className="status-message" role="status">{message}</p>}
        </section>

        <section className="notes-section">
          <div className="collection-intro">
            <div>
              <p className="eyebrow">LITTLE PIECES OF YOU</p>
              <h2>Your collection <span className="count-pill">{notes.length}</span></h2>
              <p className="muted">Every thought has a place.</p>
            </div>
            <span className="collection-flower" aria-hidden="true">✿</span>
          </div>

          <div className="collection-tools">
            <div className="search-box">
              <span>⌕</span>
              <input aria-label="Search notes" placeholder="Find a thought..." value={search}
                onChange={e => setSearch(e.target.value)} />
              {search && <button onClick={() => setSearch('')} aria-label="Clear search">×</button>}
            </div>
            <select aria-label="Sort notes" value={sort} onChange={e => setSort(e.target.value)}>
              <option value="newest">Newest first</option>
              <option value="title">Title A–Z</option>
            </select>
          </div>

          {visibleNotes.length > 0 ? (
            <div className="notes-grid">
              {visibleNotes.map((note, index) => (
                <article className="note-card" key={note.id}>
                  <div className="note-card-top">
                    <span className="note-icon">{['✿', '☀', '✦', '♡', '❋', '✧'][index % 6]}</span>
                    <div className="note-actions">
                      <button title="Edit note" onClick={() => editNote(note)}>Edit</button>
                      <button className="delete-action" title="Delete note" onClick={() => deleteNote(note.id)}>Remove</button>
                    </div>
                  </div>
                  <h3>{note.key}</h3>
                  <p>{note.value}</p>
                  <div className="note-card-footer">A thought worth keeping <span>✦</span></div>
                </article>
              ))}
            </div>
          ) : (
            <div className="empty-state">
              <div className="empty-illustration"><span>☀</span><i>✦</i></div>
              <h3>{search ? 'No thoughts found' : 'A little room for something wonderful'}</h3>
              <p>{search ? 'Try another word or phrase.' : 'Your collection is waiting for its first little story.'}</p>
              {search && <button className="text-btn" onClick={() => setSearch('')}>Clear search</button>}
            </div>
          )}

          {!search && (
            <div className="pagination">
              <button className="secondary-btn" disabled={page === 0}
                onClick={() => setPage(p => p - 1)}>← Earlier</button>
              <span>Page {page + 1} <span className="muted">of {Math.max(totalPages, 1)}</span></span>
              <button className="secondary-btn" disabled={page + 1 >= totalPages}
                onClick={() => setPage(p => p + 1)}>Later →</button>
            </div>
          )}
        </section>
      </main>
      <footer><span>☀</span> MADE FOR YOUR THOUGHTS <span>✿</span> KEPT JUST FOR YOU</footer>
    </div>
  )
}

export default App
