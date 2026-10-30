import React, { useEffect, useState, useCallback } from 'react'
import { userApi, subscriptionApi } from '../services/apiClient.js'

const emptyForm = { username: '', email: '', password: '', role: 'USER' }

export default function Users() {
  const [users, setUsers] = useState([])
  const [error, setError] = useState('')
  const [subCounts, setSubCounts] = useState({})
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState(emptyForm)
  const [formMsg, setFormMsg] = useState('')
  const [formErr, setFormErr] = useState('')

  const load = useCallback(async () => {
    try {
      const res = await userApi.getAll()
      setUsers(res.data)
      const counts = await Promise.all(res.data.map(async account => {
        try {
          const subscriptions = await subscriptionApi.getByUser(account.id)
          return [account.id, subscriptions.data.length]
        } catch {
          return [account.id, 0]
        }
      }))
      setSubCounts(Object.fromEntries(counts))
      setError('')
    } catch {
      setError('Failed to load users.')
    }
  }, [])

  useEffect(() => { load() }, [load])

  const handleAddUser = async (e) => {
    e.preventDefault()
    setFormErr('')
    setFormMsg('')
    try {
      await userApi.create(form)
      setFormMsg(`Account "${form.username}" created successfully.`)
      setForm(emptyForm)
      load()
    } catch (err) {
      setFormErr(err.response?.data?.error || 'Failed to create account.')
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>User management</h2>
          <p className="page-subtitle">Manage accounts and access from the same RecurringFlex workspace.</p>
        </div>
        <button className="btn btn-primary btn-sm" onClick={() => { setShowForm(!showForm); setFormErr(''); setFormMsg('') }}>
          {showForm ? 'Close' : '+ Add account'}
        </button>
      </div>
      {error && <div className="error-msg">{error}</div>}

      {showForm && (
        <div className="table-card" style={{ marginBottom: 24 }}>
          <h3 style={{ marginBottom: 14 }}>Create an account</h3>
          {formMsg && <div className="success-msg">{formMsg}</div>}
          {formErr && <div className="error-msg">{formErr}</div>}
          <form onSubmit={handleAddUser}>
            <div className="grid-2">
              <div className="form-group"><label>Username</label><input value={form.username} onChange={e => setForm({ ...form, username: e.target.value })} required /></div>
              <div className="form-group"><label>Email</label><input type="email" value={form.email} onChange={e => setForm({ ...form, email: e.target.value })} required /></div>
              <div className="form-group"><label>Password</label><input type="password" value={form.password} onChange={e => setForm({ ...form, password: e.target.value })} required minLength={6} /></div>
              <div className="form-group"><label>Access level</label>
                <select value={form.role} onChange={e => setForm({ ...form, role: e.target.value })}>
                  <option value="USER">Member</option><option value="ADMIN">Manager</option>
                </select>
              </div>
            </div>
            <button className="btn btn-primary" type="submit">Create account</button>
          </form>
        </div>
      )}

      <div className="table-card">
        {users.length === 0 ? <div className="empty-state">No registered users.</div> : (
          <table>
            <thead><tr><th>ID</th><th>Username</th><th>Email</th><th>Access</th><th>Subscriptions</th><th>Registered</th></tr></thead>
            <tbody>
              {users.map(account => (
                <tr key={account.id}>
                  <td>#{account.id}</td>
                  <td>{account.username}</td>
                  <td>{account.email}</td>
                  <td><span className={`badge ${account.role}`}>{account.role === 'ADMIN' ? 'Manager' : 'Member'}</span></td>
                  <td>{subCounts[account.id] ?? '...'}</td>
                  <td>{new Date(account.createdAt).toLocaleDateString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  )
}
