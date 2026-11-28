import React, { useEffect, useState } from 'react'
import { mailApi, notificationApi, userApi } from '../services/apiClient.js'
import { useAuth } from '../context/AuthContext.jsx'

const emptyForm = { to: '', subject: '', body: '' }
const emptyNotificationForm = { userIds: [], title: '', message: '' }

export default function AdminMail() {
  const { user } = useAuth()
  const canManage = user?.role === 'ADMIN'
  const [form, setForm] = useState(emptyForm)
  const [notificationForm, setNotificationForm] = useState(emptyNotificationForm)
  const [selectedUser, setSelectedUser] = useState('')
  const [sendToAll, setSendToAll] = useState(false)
  const [users, setUsers] = useState([])
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    if (!canManage) return
    userApi.getAll()
      .then(res => setUsers(res.data))
      .catch(() => setError('Failed to load users.'))
  }, [canManage])

  const handleUserChange = (id) => {
    setSelectedUser(id)
    const account = users.find(u => String(u.id) === String(id))
    setForm(prev => ({ ...prev, to: account?.email || '' }))
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setSuccess('')
    setLoading(true)
    try {
      await mailApi.send(form)
      setSuccess('Email sent.')
      setForm(emptyForm)
      setSelectedUser('')
    } catch (err) {
      setError(err.response?.data?.message || err.response?.data?.error || 'Failed to send email.')
    } finally {
      setLoading(false)
    }
  }

  const handleNotificationSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setSuccess('')
    const userIds = sendToAll ? users.map(account => account.id) : notificationForm.userIds.map(Number)
    if (!userIds.length) {
      setError('Select at least one recipient.')
      return
    }
    setLoading(true)
    try {
      const res = await notificationApi.send({
        userIds,
        title: notificationForm.title,
        message: notificationForm.message
      })
      setSuccess(`${res.data.created} in-app notification(s) sent.`)
      setNotificationForm(emptyNotificationForm)
      setSendToAll(false)
    } catch (err) {
      const detail = err.response?.data?.error || err.response?.data?.message || err.message
      const status = err.response?.status ? `HTTP ${err.response.status}: ` : ''
      setError(detail ? `Failed to send notification: ${status}${detail}` : 'Failed to send notification.')
    } finally {
      setLoading(false)
    }
  }

  if (!canManage) return <div className="empty-state">Admin access required.</div>

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Email &amp; notifications</h2>
          <p className="page-subtitle">Send email through Gmail SMTP or push notifications into users&rsquo; in-app bell menu.</p>
        </div>
      </div>
      {error && <div className="error-msg">{error}</div>}
      {success && <div className="success-msg">{success}</div>}
      <div className="table-card">
        <h3 style={{ marginBottom: 12 }}>Compose email</h3>
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Choose a user</label>
            <select value={selectedUser} onChange={e => handleUserChange(e.target.value)}>
              <option value="">Enter an address manually...</option>
              {users.filter(u => u.email).map(account => (
                <option key={account.id} value={account.id}>
                  {account.username} ({account.email})
                </option>
              ))}
            </select>
          </div>
          <div className="form-group">
            <label>To</label>
            <input type="email" value={form.to} onChange={e => setForm({ ...form, to: e.target.value })} placeholder="user@example.com" required />
          </div>
          <div className="form-group">
            <label>Subject</label>
            <input type="text" value={form.subject} onChange={e => setForm({ ...form, subject: e.target.value })} required />
          </div>
          <div className="form-group">
            <label>Message</label>
            <textarea rows="8" value={form.body} onChange={e => setForm({ ...form, body: e.target.value })} required />
          </div>
          <button className="btn btn-primary" type="submit" disabled={loading}>
            {loading ? 'Sending...' : 'Send email'}
          </button>
        </form>
      </div>

      <div className="table-card" style={{ marginTop: 20 }}>
        <h3 style={{ marginBottom: 12 }}>Send in-app notification</h3>
        <form onSubmit={handleNotificationSubmit}>
          <div className="form-group">
            <label style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <input type="checkbox" checked={sendToAll} onChange={e => {
                setSendToAll(e.target.checked)
                if (e.target.checked) setNotificationForm(prev => ({ ...prev, userIds: [] }))
              }} />
              Send to all users
            </label>
          </div>
          {!sendToAll && (
            <div className="form-group">
              <label>Recipients</label>
              <select
                multiple
                value={notificationForm.userIds}
                onChange={e => setNotificationForm(prev => ({
                  ...prev,
                  userIds: Array.from(e.target.selectedOptions, option => option.value)
                }))}
                style={{ minHeight: 120 }}
              >
                {users.map(account => (
                  <option key={account.id} value={account.id}>
                    {account.username} (ID: {account.id})
                  </option>
                ))}
              </select>
            </div>
          )}
          <div className="form-group">
            <label>Title</label>
            <input type="text" maxLength={150} value={notificationForm.title} onChange={e => setNotificationForm({ ...notificationForm, title: e.target.value })} required />
          </div>
          <div className="form-group">
            <label>Message</label>
            <textarea rows="6" maxLength={500} value={notificationForm.message} onChange={e => setNotificationForm({ ...notificationForm, message: e.target.value })} required />
          </div>
          <button className="btn btn-primary" type="submit" disabled={loading}>
            {loading ? 'Sending...' : 'Send notification'}
          </button>
        </form>
      </div>
    </div>
  )
}
