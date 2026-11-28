import React, { useCallback, useEffect, useState } from 'react'
import { notificationApi } from '../services/apiClient.js'
import { useAuth } from '../context/AuthContext.jsx'

export default function Notifications() {
  const { user } = useAuth()
  const [notifications, setNotifications] = useState([])
  const [filter, setFilter] = useState('ALL')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const load = useCallback(async () => {
    if (!user?.userId) return
    setLoading(true)
    try {
      const res = await notificationApi.getByUser(user.userId)
      setNotifications(res.data || [])
      setError('')
    } catch {
      setError('Failed to load notifications.')
    } finally {
      setLoading(false)
    }
  }, [user?.userId])

  useEffect(() => { load() }, [load])

  const handleMarkRead = async (notification) => {
    try {
      await notificationApi.markRead(notification.id, user.userId)
      await load()
    } catch {
      setError('Failed to mark notification as read.')
    }
  }

  const handleMarkAll = async () => {
    try {
      await notificationApi.markAllRead(user.userId)
      await load()
    } catch {
      setError('Failed to mark notifications as read.')
    }
  }

  const visible = filter === 'UNREAD'
    ? notifications.filter(notification => !notification.read)
    : notifications

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Notifications</h2>
          <p className="page-subtitle">Expiry reminders, renewals, expirations, and payment failures.</p>
        </div>
        <div className="toolbar" style={{ margin: 0 }}>
          <button className={`btn btn-sm ${filter === 'ALL' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setFilter('ALL')}>All</button>
          <button className={`btn btn-sm ${filter === 'UNREAD' ? 'btn-primary' : 'btn-outline'}`} onClick={() => setFilter('UNREAD')}>Unread</button>
          <button className="btn btn-outline btn-sm" onClick={handleMarkAll} disabled={!notifications.some(n => !n.read)}>Mark all read</button>
        </div>
      </div>
      {error && <div className="error-msg">{error}</div>}
      {loading && <div className="empty-state">Loading notifications...</div>}
      {!loading && (
        <div className="notification-list">
          {visible.length === 0 ? <div className="empty-state">No notifications to show.</div> : visible.map(notification => (
            <div className={`notification-row ${notification.read ? '' : 'unread'}`} key={notification.id}>
              <div className="notification-body">
                <div className="notification-title">{notification.title}</div>
                <div className="notification-message">{notification.message}</div>
                <div className="notification-time">
                  <span className={`badge ${notification.type}`}>{notification.type}</span>
                  {' '}Event: {new Date(notification.eventDate).toLocaleString()}
                  {' '}· Received: {new Date(notification.createdAt).toLocaleString()}
                </div>
              </div>
              {!notification.read && (
                <button className="btn btn-outline btn-sm" onClick={() => handleMarkRead(notification)}>Mark read</button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
