import React from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'
import NotificationBell from './NotificationBell.jsx'

export default function Layout() {
  const { user, logout } = useAuth()
  const canManage = user?.role === 'ADMIN'
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <div className="layout">
      <aside className="sidebar">
        <div className="brand">RecurringFlex</div>
        <div className="brand-sub">Subscription workspace</div>
        <nav>
          <div className="nav-label">Workspace</div>
          <NavLink to="/app" end className={({ isActive }) => (isActive ? 'active' : '')}>Overview</NavLink>
          <NavLink to="/app/plans" className={({ isActive }) => (isActive ? 'active' : '')}>Plans</NavLink>
          <NavLink to="/app/subscriptions" className={({ isActive }) => (isActive ? 'active' : '')}>Subscriptions</NavLink>
          <NavLink to="/app/payments" className={({ isActive }) => (isActive ? 'active' : '')}>Payments</NavLink>
          <NavLink to="/app/insights" className={({ isActive }) => (isActive ? 'active' : '')}>Insights</NavLink>
          <NavLink to="/app/notifications" className={({ isActive }) => (isActive ? 'active' : '')}>Notifications</NavLink>
          {canManage && (
            <>
              <div className="nav-label nav-label-spaced">Admin</div>
              <NavLink to="/app/admin/mail" className={({ isActive }) => (isActive ? 'active' : '')}>Email &amp; notifications</NavLink>
            </>
          )}
        </nav>
        <div className="user-box">
          <NotificationBell />
          <div className="u-name">{user?.username}</div>
          <button className="btn btn-outline btn-sm btn-block" style={{ color: '#cbd5e1', borderColor: '#334155' }} onClick={handleLogout}>
            Sign Out
          </button>
        </div>
      </aside>
      <main className="main"><Outlet /></main>
    </div>
  )
}
