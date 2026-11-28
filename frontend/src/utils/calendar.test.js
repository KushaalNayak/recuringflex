import assert from 'node:assert/strict'
import test from 'node:test'
import { buildCalendarEvents, buildGoogleCalendarUrl, buildIcs, escapeIcsText } from './calendar.js'

const now = new Date('2026-11-28T12:00:00.000Z')

function subscription(overrides = {}) {
  return {
    id: 1,
    status: 'ACTIVE',
    autoRenew: true,
    startDate: '2026-11-01T10:00:00Z',
    endDate: '2026-12-01T10:00:00Z',
    plan: {
      name: 'Pro',
      billingCycle: 'MONTHLY',
      durationDays: 30
    },
    ...overrides
  }
}

test('buildIcs includes start, renewal, and one-day expiry reminder events', () => {
  const ics = buildIcs([subscription()], now)

  assert.match(ics, /BEGIN:VCALENDAR/)
  assert.match(ics, /END:VCALENDAR/)
  assert.match(ics, /UID:subscription-1-start@recurringflex/)
  assert.match(ics, /UID:subscription-1-renewal@recurringflex/)
  assert.match(ics, /UID:subscription-1-expiry-reminder@recurringflex/)
  assert.match(ics, /DTSTART:20261101T100000Z/)
  assert.match(ics, /DTSTART:20261201T100000Z/)
  assert.match(ics, /DTSTART:20261130T100000Z/)
  assert.match(ics, /SUMMARY:Reminder: Pro renews tomorrow/)
  assert.match(ics, /DTSTAMP:20261128T120000Z/)
})

test('buildCalendarEvents uses expiry instead of renewal when autoRenew is off', () => {
  const events = buildCalendarEvents([subscription({ autoRenew: false })], now)

  assert.equal(events.length, 3)
  assert.ok(events.some(event => event.uid === 'subscription-1-expiry@recurringflex'))
  assert.ok(!events.some(event => event.uid === 'subscription-1-renewal@recurringflex'))
})

test('buildCalendarEvents skips invalid dates and duplicate subscription ids', () => {
  const invalid = subscription({ id: 2, endDate: 'not-a-date' })
  const cancelled = subscription({ id: 3, status: 'CANCELLED' })
  const events = buildCalendarEvents([subscription(), subscription(), invalid, cancelled])

  assert.equal(events.length, 3)
  assert.equal(events.filter(event => event.uid.includes('-start')).length, 1)
  assert.ok(!events.some(event => event.uid.includes('subscription-2')))
  assert.ok(!events.some(event => event.uid.includes('subscription-3')))
})

test('buildGoogleCalendarUrl prefills the renewal event in Google Calendar', () => {
  const url = buildGoogleCalendarUrl(buildCalendarEvents([subscription()], now))
  const parsed = new URL(url)

  assert.equal(parsed.origin, 'https://calendar.google.com')
  assert.equal(parsed.pathname, '/calendar/render')
  assert.equal(parsed.searchParams.get('action'), 'TEMPLATE')
  assert.equal(parsed.searchParams.get('text'), 'Pro renewal')
  assert.equal(parsed.searchParams.get('dates'), '20261201T100000Z/20261201T110000Z')
  assert.equal(parsed.searchParams.get('ctz'), 'UTC')
})

test('buildGoogleCalendarUrl returns null when there are no valid events', () => {
  assert.equal(buildGoogleCalendarUrl([]), null)
})

test('escapeIcsText escapes calendar text delimiters', () => {
  assert.equal(escapeIcsText('Pro, Basic; Plus\nCare'), 'Pro\\, Basic\\; Plus\\nCare')
})
