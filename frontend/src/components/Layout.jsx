import React from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const canManage = user?.role === 'ADMIN'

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
          {canManage && (
            <>
              <div className="nav-label nav-label-spaced">Management</div>
              <NavLink to="/app/users" className={({ isActive }) => (isActive ? 'active' : '')}>Users</NavLink>
            </>
          )}
        </nav>
        <div className="user-box">
          <div className="u-name">{user?.username}</div>
          <div className="u-role">
            <span className={`badge ${canManage ? 'ROLE_ADMIN' : 'USER'}`}>
              {canManage ? 'Workspace manager' : 'Member'}
            </span>
          </div>
          <button className="btn btn-outline btn-sm btn-block" style={{ color: '#cbd5e1', borderColor: '#334155' }} onClick={handleLogout}>
            Sign Out
          </button>
        </div>
      </aside>
      <main className="main"><Outlet /></main>
    </div>
  )
}
