import React, { useCallback, useEffect, useState } from 'react'
import { analyticsApi } from '../services/apiClient.js'

const palette = ['#3b82f6', '#10b981', '#f59e0b', '#7c3aed', '#ef4444', '#06b6d4']

function localDate(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function presetRange(months) {
  const to = new Date()
  const from = new Date()
  if (months === null) {
    from.setFullYear(2000, 0, 1)
  } else {
    from.setMonth(from.getMonth() - months)
  }
  return { from: localDate(from), to: localDate(to) }
}

export default function Insights() {
  const [range, setRange] = useState(() => presetRange(12))
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const load = useCallback(async () => {
    if (!range.from || !range.to) return
    setLoading(true)
    try {
      const res = await analyticsApi.getSpending({ from: range.from, to: range.to })
      setData(res.data)
      setError('')
    } catch (err) {
      const status = err.response?.status
      setError(status
        ? `Failed to load spending insights (HTTP ${status}). Are the services running?`
        : 'Failed to load spending insights. Are the services running?')
    } finally {
      setLoading(false)
    }
  }, [range.from, range.to])

  useEffect(() => { load() }, [load])

  const fmt = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' })
  const monthly = data?.monthlySpending || []
  const categories = data?.categoryBreakdown || []
  const trend = data?.spendingTrend || []
  const costs = data?.subscriptionCosts || []
  const renewals = data?.upcomingRenewals || []
  const history = data?.paymentHistory || []
  const maxMonthly = Math.max(1, ...monthly.map(point => Number(point.amount)))
  const maxCost = Math.max(1, ...costs.map(point => Number(point.amount)))

  let pieBackground = '#e2e8f0'
  let cursor = 0
  if (categories.length > 0) {
    const total = categories.reduce((sum, item) => sum + Number(item.amount), 0)
    const stops = categories.map((item, index) => {
      const start = cursor
      const share = total > 0 ? Number(item.amount) / total * 100 : 0
      cursor += share
      return `${palette[index % palette.length]} ${start}% ${cursor}%`
    })
    pieBackground = `conic-gradient(${stops.join(', ')})`
  }

  const trendPoints = trend.map((point, index) => {
    const x = trend.length === 1 ? 300 : index * (600 / (trend.length - 1))
    const max = Math.max(1, ...trend.map(item => Number(item.amount)))
    const y = 150 - Number(point.amount) / max * 130
    return `${x},${y}`
  }).join(' ')

  return (
    <div>
      <div className="page-header">
        <div>
          <h2>Spending insights</h2>
          <p className="page-subtitle">Successful payments, category mix, renewal costs, and spending trends.</p>
        </div>
        <div className="toolbar" style={{ margin: 0 }}>
          <button className={`btn btn-sm ${range.from === presetRange(1).from ? 'btn-primary' : 'btn-outline'}`} onClick={() => setRange(presetRange(1))}>30 days</button>
          <button className={`btn btn-sm ${range.from === presetRange(3).from ? 'btn-primary' : 'btn-outline'}`} onClick={() => setRange(presetRange(3))}>3 months</button>
          <button className={`btn btn-sm ${range.from === presetRange(12).from ? 'btn-primary' : 'btn-outline'}`} onClick={() => setRange(presetRange(12))}>12 months</button>
          <button className={`btn btn-sm ${range.from === presetRange(null).from ? 'btn-primary' : 'btn-outline'}`} onClick={() => setRange(presetRange(null))}>All</button>
        </div>
      </div>

      <div className="chart-filters">
        <div className="form-group"><label>From</label><input type="date" value={range.from} onChange={e => setRange({ ...range, from: e.target.value })} /></div>
        <div className="form-group"><label>To</label><input type="date" value={range.to} onChange={e => setRange({ ...range, to: e.target.value })} /></div>
        <button className="btn btn-primary" onClick={load} disabled={loading}>{loading ? 'Loading...' : 'Apply'}</button>
      </div>

      {error && <div className="error-msg">{error}</div>}
      {loading && <div className="empty-state">Loading insights...</div>}

      {!loading && data && (
        <>
          <div className="stats-grid">
            <div className="stat-card blue"><div className="stat-label">Total spent</div><div className="stat-value">{fmt.format(data.totalSpending)}</div></div>
            <div className="stat-card green"><div className="stat-label">This month</div><div className="stat-value">{fmt.format(data.currentMonthSpending)}</div></div>
            <div className="stat-card amber"><div className="stat-label">This year</div><div className="stat-value">{fmt.format(data.currentYearSpending)}</div></div>
            <div className="stat-card blue"><div className="stat-label">Upcoming renewals</div><div className="stat-value">{fmt.format(data.upcomingRenewalTotal)}</div></div>
            <div className="stat-card green"><div className="stat-label">Most expensive</div><div className="stat-value stat-value-text">{data.mostExpensiveSubscription?.name || 'None'}</div><div className="stat-foot">{fmt.format(data.mostExpensiveSubscription?.amount || 0)}</div></div>
          </div>

          <div className="stats-grid" style={{ marginBottom: 20 }}>
            <div className="stat-card green"><div className="stat-label">Active</div><div className="stat-value">{data.statusCounts?.active || 0}</div></div>
            <div className="stat-card red"><div className="stat-label">Expired</div><div className="stat-value">{data.statusCounts?.expired || 0}</div></div>
            <div className="stat-card amber"><div className="stat-label">Cancelled</div><div className="stat-value">{data.statusCounts?.cancelled || 0}</div></div>
            <div className="stat-card blue"><div className="stat-label">Subscriptions</div><div className="stat-value">{data.statusCounts?.total || 0}</div></div>
          </div>

          <div className="insights-grid">
            <div className="chart-card">
              <h3>Monthly spending</h3>
              {monthly.length === 0 ? <div className="empty-state">No successful payments in this range.</div> : (
                <div className="bar-chart">
                  {monthly.map(point => (
                    <div className="bar-column" key={point.period}>
                      <div className="bar-value">{fmt.format(point.amount)}</div>
                      <div className="bar-track"><div className="bar-fill" style={{ height: `${Number(point.amount) / maxMonthly * 100}%` }} /></div>
                      <div className="bar-label">{point.period}</div>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="chart-card">
              <h3>Category breakdown</h3>
              {categories.length === 0 ? <div className="empty-state">No category data available.</div> : (
                <div className="pie-layout">
                  <div className="pie-chart" style={{ background: pieBackground }}><span>{categories.length}</span></div>
                  <div className="pie-legend">
                    {categories.map((item, index) => (
                      <div className="legend-row" key={item.category}>
                        <span className="legend-dot" style={{ backgroundColor: palette[index % palette.length] }} />
                        <span>{item.category}</span>
                        <strong>{fmt.format(item.amount)}</strong>
                        <span className="muted">{Number(item.percentage).toFixed(1)}%</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>

            <div className="chart-card">
              <h3>Spending trend</h3>
              {trend.length === 0 ? <div className="empty-state">No trend data available.</div> : (
                <div className="trend-chart">
                  <svg viewBox="0 0 600 170" preserveAspectRatio="none" role="img" aria-label="Monthly spending trend">
                    <polyline points={trendPoints} fill="none" stroke="#3b82f6" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
                    {trend.map((point, index) => {
                      const x = trend.length === 1 ? 300 : index * (600 / (trend.length - 1))
                      const max = Math.max(1, ...trend.map(item => Number(item.amount)))
                      const y = 150 - Number(point.amount) / max * 130
                      return <circle key={point.period} cx={x} cy={y} r="4" fill="#2563eb" />
                    })}
                  </svg>
                  <div className="trend-labels">{trend.map(point => <span key={point.period}>{point.period}</span>)}</div>
                </div>
              )}
            </div>

            <div className="chart-card">
              <h3>Subscription-wise cost</h3>
              {costs.length === 0 ? <div className="empty-state">No subscription costs available.</div> : (
                <div className="cost-list">
                  {costs.map(item => (
                    <div className="cost-row" key={item.id}>
                      <div className="cost-meta"><strong>{item.name}</strong><span>{item.category}</span></div>
                      <div className="cost-track"><div className="cost-fill" style={{ width: `${Number(item.amount) / maxCost * 100}%` }} /></div>
                      <strong>{fmt.format(item.amount)}</strong>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          <div className="grid-2">
            <div className="table-card">
              <h3 style={{ marginBottom: 14 }}>Upcoming renewals</h3>
              {renewals.length === 0 ? <div className="empty-state">No renewals in the next 30 days.</div> : (
                <table>
                  <thead><tr><th>Subscription</th><th>Renewal date</th><th>In</th><th>Cost</th></tr></thead>
                  <tbody>
                    {renewals.map(item => (
                      <tr key={item.id}>
                        <td>{item.name}</td>
                        <td>{item.renewalDate}</td>
                        <td>{item.daysUntil} day{item.daysUntil === 1 ? '' : 's'}</td>
                        <td>{fmt.format(item.amount)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>

            <div className="table-card">
              <h3 style={{ marginBottom: 14 }}>Payment history</h3>
              {history.length === 0 ? <div className="empty-state">No successful payments in this range.</div> : (
                <table>
                  <thead><tr><th>Date</th><th>Subscription</th><th>Reference</th><th>Amount</th></tr></thead>
                  <tbody>
                    {history.map(item => (
                      <tr key={item.id}>
                        <td>{item.date}</td>
                        <td>{item.subscriptionName}</td>
                        <td>{item.referenceId}</td>
                        <td>{fmt.format(item.amount)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>
        </>
      )}
    </div>
  )
}
