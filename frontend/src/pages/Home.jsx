import React from 'react'
import { Link } from 'react-router-dom'
import { planApi } from '../services/apiClient.js'

export default function Home() {
  const [plans, setPlans] = React.useState([])

  React.useEffect(() => { planApi.getAll().then(r => setPlans(r.data)).catch(() => {}) }, [])

  return (
    <div className="home">
      <header className="home-header">
        <div className="home-header-inner">
          <span className="home-logo">RecurringFlex</span>
          <div className="home-header-links">
            <Link to="/login" className="btn btn-outline btn-sm">Sign In</Link>
            <Link to="/register" className="btn btn-primary btn-sm">Get Started</Link>
          </div>
        </div>
      </header>

      <section className="hero">
        <div className="hero-inner">
          <span className="hero-badge">Microservices-Powered</span>
          <h1 className="hero-title">Recurring Revenue<br />&amp; Subscription Lifecycle<br />Management Engine</h1>
          <p className="hero-sub">
            Manage recurring billing plans, automate renewals and track subscription states
            — all secured with JWT and coordinated across microservices via Eureka.
          </p>
          <div className="hero-buttons">
            <Link to="/register" className="btn btn-primary">Create Free Account</Link>
            <Link to="/login" className="btn btn-outline" style={{ borderColor:'#475569' }}>Sign In</Link>
          </div>
        </div>
      </section>

      <section className="features-section">
        <h2 className="section-title">Built for Scale</h2>
        <p className="section-sub">A production-style microservices architecture for real subscription workflows.</p>
        <div className="feature-grid">
          {[
            { icon:'&#x1F504;', title:'Recurring Billing', desc:'Auto-generate payments on a configurable schedule (monthly, quarterly, yearly).' },
            { icon:'&#x1F513;', title:'JWT Security', desc:'Every endpoint secured with HMAC-SHA-256 JWT; gateway validates every request.' },
            { icon:'&#x1F310;', title:'Eureka Discovery', desc:'All services register and discover each other automatically via Netflix Eureka.' },
            { icon:'&#x1F6E4;', title:'API Gateway', desc:'Single entry point handling routing, CORS and centralized authentication.' },
            { icon:'&#x1F4CA;', title:'Lifecycle Tracking', desc:'Track ACTIVE, EXPIRED and CANCELLED states with automated expiry schedulers.' },
            { icon:'&#x1F916;', title:'Mock Payments', desc:'Simulated payment authorization without touching real payment gateways.' },
          ].map((f, i) => (
            <div className="feature-card" key={i}>
              <span className="feature-icon" dangerouslySetInnerHTML={{ __html: f.icon }} />
              <h3>{f.title}</h3>
              <p>{f.desc}</p>
            </div>
          ))}
        </div>
      </section>

      {plans.length > 0 && (
        <section className="plans-preview">
          <h2 className="section-title">Simple, Transparent Pricing</h2>
          <p className="section-sub">Choose the plan that fits your needs.</p>
          <div className="plans-grid">
            {plans.map(p => (
              <div className="plan-card" key={p.id}>
                <div className="plan-name">{p.name}</div>
                <div className="plan-desc">{p.description}</div>
                <div className="plan-price">${p.price}</div>
                <div className="plan-cycle">{p.billingCycle} &middot; {p.durationDays} days</div>
                <Link to="/register" className="btn btn-primary btn-block" style={{ marginTop:12 }}>Get Started</Link>
              </div>
            ))}
          </div>
        </section>
      )}

      <section className="tech-section">
        <h2 className="section-title">Technology Stack</h2>
        <div className="tech-grid">
          {['Java 21 / Spring Boot 3','Spring Cloud Gateway','Netflix Eureka','OpenFeign','React 18 / Vite','MySQL / H2 Demo'].map((t,i)=>(
            <div className="tech-chip" key={i}>{t}</div>
          ))}
        </div>
      </section>

      <footer className="home-footer">
        <p>RecurringFlex Systems &copy; 2026 &middot; Recurring Revenue &amp; Subscription Lifecycle Engine</p>
      </footer>
    </div>
  )
}