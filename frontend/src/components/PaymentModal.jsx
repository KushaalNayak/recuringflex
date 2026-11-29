import React, { useState, useEffect, useRef } from 'react'
import { QRCodeSVG } from 'qrcode.react'
import { subscriptionApi } from '../services/apiClient.js'
import { useAuth } from '../context/AuthContext.jsx'

export default function PaymentModal({ plan, userId, onClose, onSuccess }) {
  const { user: authUser } = useAuth()
  const effectiveUserId = userId || authUser?.userId || authUser?.id
  const [step, setStep] = useState('checkout')
  const [count, setCount] = useState(6)
  const [txnId] = useState('TXN' + Math.random().toString(36).slice(2, 10).toUpperCase())
  const [autoRenew, setAutoRenew] = useState(true)
  const [error, setError] = useState('')
  const timerRef = useRef(null)

  const qrValue = `upi://pay?pa=recurringflex@ybl&pn=RecurringFlex&am=${plan.price}&cu=USD&tn=${txnId}&tr=MOCK-${Date.now()}`

  useEffect(() => {
    if (step !== 'qr') return
    if (count <= 0) {
      setStep('processing')
      subscriptionApi
        .activate({ userId: Number(effectiveUserId), planId: plan.id, autoRenew })
        .then((res) => {
          setStep('success')
          setTimeout(() => onSuccess && onSuccess(res.data), 1800)
        })
        .catch((e) => {
          const msg = e.response?.data?.message || e.response?.data?.error || 'Payment failed. Please try again.'
          setError(msg)
          setStep('error')
        })
      return
    }
    timerRef.current = setTimeout(() => setCount((c) => c - 1), 1000)
    return () => clearTimeout(timerRef.current)
  }, [step, count, autoRenew])

  const fmt = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' })

  if (!plan) return null

  return (
    <div className="modal-overlay" onClick={(e) => e.target === e.currentTarget && step !== 'qr' && onClose()}>
      <div className="modal checkout-modal">
        {step === 'checkout' && (
          <>
            <div className="modal-top-bar">
              <span className="checkout-brand">RecurringFlex Payments</span>
              <button className="modal-close" onClick={onClose}>&times;</button>
            </div>
            <div className="modal-body">
              <div className="checkout-plan-icon">
                <span className="checkout-plan-emoji">&#x1F4B3;</span>
              </div>
              <div className="checkout-amount">{fmt.format(plan.price)}</div>
              <div className="checkout-plan-name">{plan.name}</div>
              <div className="checkout-detail-row"><span>Plan</span><span>{plan.name} ({plan.billingCycle})</span></div>
              <div className="checkout-detail-row"><span>Duration</span><span>{plan.durationDays} days</span></div>
              <div className="checkout-detail-row"><span>Payment Method</span><span>QR / UPI</span></div>
              <label className="checkout-toggle">
                <input type="checkbox" checked={autoRenew} onChange={e => setAutoRenew(e.target.checked)} />
                <span>Renew automatically before expiry</span>
              </label>
              <button className="btn btn-primary btn-block checkout-pay-btn" onClick={() => setStep('qr')}>
                Pay {fmt.format(plan.price)}
              </button>
              <p className="checkout-note">This is a simulated payment &mdash; no real money is charged.</p>
            </div>
          </>
        )}

        {step === 'qr' && (
          <>
            <div className="modal-top-bar">
              <span className="checkout-brand">Scan to Pay</span>
              <button className="modal-close" onClick={onClose}>&times;</button>
            </div>
            <div className="modal-body qr-step">
              <div className="qr-timer-bar"><div className="qr-timer-fill" style={{ animationDuration: '6s' }} /></div>
              <p className="qr-instruction">Scan this QR code to complete payment</p>
              <div className="qr-wrapper">
                <QRCodeSVG value={qrValue} size={210} bgColor="#ffffff" fgColor="#0f172a" level="M" includeMargin />
              </div>
              <div className="qr-amount">{fmt.format(plan.price)}</div>
              <p className="qr-txn">Transaction: {txnId}</p>
              <div className="qr-countdown">{count}s</div>
              <p className="qr-sub">Waiting for confirmation...</p>
            </div>
          </>
        )}

        {step === 'processing' && (
          <>
            <div className="modal-top-bar">
              <span className="checkout-brand">Processing Payment</span>
            </div>
            <div className="modal-body" style={{ textAlign: 'center', padding: '50px 30px' }}>
              <div className="spinner" />
              <p style={{ marginTop: 16, color: '#475569' }}>Confirming your subscription...</p>
            </div>
          </>
        )}

        {step === 'success' && (
          <>
            <div className="modal-top-bar modal-top-success">
              <span className="checkout-brand">Payment Successful</span>
            </div>
            <div className="modal-body" style={{ textAlign: 'center', padding: '40px 30px' }}>
              <div className="success-checkmark">&#x2714;</div>
              <h3 style={{ margin: '16px 0 6px', color: '#15803d' }}>Subscription Activated</h3>
              <p style={{ color: '#475569', fontSize: '0.9rem' }}>{plan.name} &mdash; {plan.durationDays} days</p>
            </div>
          </>
        )}

        {step === 'error' && (
          <>
            <div className="modal-top-bar modal-top-error">
              <span className="checkout-brand">Payment Failed</span>
              <button className="modal-close" onClick={onClose}>&times;</button>
            </div>
            <div className="modal-body" style={{ textAlign: 'center', padding: '40px 30px' }}>
              <div className="fail-icon">&#x2718;</div>
              <p style={{ color: '#b91c1c', margin: '16px 0' }}>{error}</p>
              <button className="btn btn-primary" onClick={onClose}>Try Again</button>
            </div>
          </>
        )}
      </div>
    </div>
  )
}