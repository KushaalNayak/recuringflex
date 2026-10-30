import React from 'react'

export default function PlanDetailModal({ plan, onClose, onSubscribe }) {
  if (!plan) return null
  const fmt = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' })
  const features = (plan.features || plan.description || '').split('\n').map(f => f.trim()).filter(Boolean)

  return (
    <div className="modal-overlay" onClick={(e) => e.target === e.currentTarget && onClose()}>
      <div className="modal plan-detail-modal">
        <div className="modal-top-bar modal-top-plans">
          <span className="checkout-brand">{plan.name}</span>
          <button className="modal-close" onClick={onClose}>&times;</button>
        </div>
        <div className="modal-body">
          <div className="pd-header">
            <div className="pd-price">{fmt.format(plan.price)}</div>
            <div className="pd-cycle">{plan.billingCycle} &middot; {plan.durationDays} days</div>
          </div>
          <p className="pd-desc">{plan.description}</p>
          <h4 style={{ margin: '18px 0 8px', color: '#1e293b' }}>What you get</h4>
          <ul className="pd-features">
            {features.map((f, i) => (
              <li key={i}><span className="pd-check">&#x2714;</span>{f}</li>
            ))}
          </ul>
          {plan.active && (
            <div className="toolbar" style={{ marginTop: 22 }}>
              <button className="btn btn-primary btn-block" onClick={() => onSubscribe(plan)}>Subscribe now</button>
            </div>
          )}
          {!plan.active && <p className="checkout-note">This plan is not currently available.</p>}
        </div>
      </div>
    </div>
  )
}