import React, { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { notificationApi } from '../services/apiClient.js'
import { useAuth } from '../context/AuthContext.jsx'

export default function NotificationBell() {
  const { user } = useAuth()
  const [count, setCount] = useState(0)
  const [items, setItems] = useState([])
  const [open, setOpen] = useState(false)
  const containerRef = useRef(null)

  const load = async () => {
    if (!user?.userId) return
    try {
      const [countRes, itemsRes] = await Promise.all([
        notificationApi.getUnreadCount(user.userId),
        notificationApi.getByUser(user.userId)
      ])
      setCount(Number(countRes.data.count) || 0)
      setItems((itemsRes.data || []).slice(0, 5))
    } catch {
      setItems([])
    }
  }

  useEffect(() => {
    load()
    const timer = setInterval(load, 60000)
    return () => clearInterval(timer)
  }, [user?.userId])

  useEffect(() => {
    const handleClick = (event) => {
      if (containerRef.current && !containerRef.current.contains(event.target)) setOpen(false)
    }
    document.addEventListener('mousedown', handleClick)
    return () => document.removeEventListener('mousedown', handleClick)
  }, [])

  const handleMarkRead = async (notification) => {
    try {
      await notificationApi.markRead(notification.id, user.userId)
      await load()
    } catch {
      setOpen(false)
    }
  }

  const handleMarkAll = async () => {
    try {
      await notificationApi.markAllRead(user.userId)
      await load()
    } catch {
      setOpen(false)
    }
  }

  if (!user?.userId) return null

  return (
    <div className="notification-container" ref={containerRef}>
      <button className="notification-bell" onClick={() => setOpen(!open)} aria-label="Notifications">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
          <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
          <path d="M13.7 21a2 2 0 0 1-3.4 0" />
        </svg>
        {count > 0 && <span className="notification-count">{count > 99 ? '99+' : count}</span>}
      </button>
      {open && (
        <div className="notification-menu">
          <div className="notification-menu-header">
            <strong>Notifications</strong>
            <button className="btn btn-outline btn-sm" onClick={handleMarkAll} disabled={count === 0}>Mark all read</button>
          </div>
          {items.length === 0 ? (
            <div className="empty-state">You are all caught up.</div>
          ) : (
            items.map(item => (
              <div className={`notification-item ${item.read ? '' : 'unread'}`} key={item.id}>
                <div className="notification-title">{item.title}</div>
                <div className="notification-message">{item.message}</div>
                <div className="notification-time">{new Date(item.createdAt || item.eventDate).toLocaleString()}</div>
                {!item.read && (
                  <div className="notification-actions">
                    <button className="btn btn-outline btn-sm" onClick={() => handleMarkRead(item)}>Mark read</button>
                  </div>
                )}
              </div>
            ))
          )}
          <Link to="/app/notifications" className="btn btn-primary btn-sm btn-block" onClick={() => setOpen(false)}>
            View all
          </Link>
        </div>
      )}
    </div>
  )
}
