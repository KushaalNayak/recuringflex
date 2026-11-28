const encoder = new TextEncoder()

export function escapeIcsText(value = '') {
  return String(value)
    .replace(/\\/g, '\\\\')
    .replace(/\n/g, '\\n')
    .replace(/,/g, '\\,')
    .replace(/;/g, '\\;')
}

export function toIcsDate(value) {
  const date = value instanceof Date ? value : new Date(value)
  if (!value || Number.isNaN(date.getTime())) return null
  return date.toISOString().replace(/[-:]/g, '').replace(/\.\d{3}/, '')
}

function foldLine(line) {
  const maxBytes = 73
  const result = []
  let current = ''
  let bytes = 0

  for (const char of Array.from(line)) {
    const length = encoder.encode(char).length
    if (bytes + length > maxBytes) {
      result.push(current)
      current = ` ${char}`
      bytes = 1 + length
    } else {
      current += char
      bytes += length
    }
  }

  result.push(current)
  return result.join('\r\n')
}

export function buildCalendarEvents(subscriptions) {
  if (!Array.isArray(subscriptions)) return []

  const events = []
  const seenUids = new Set()

  for (const subscription of subscriptions) {
    if (!subscription || subscription.status !== 'ACTIVE') continue

    const id = subscription.id
    const startDate = subscription.startDate ? new Date(subscription.startDate) : null
    const endDate = subscription.endDate ? new Date(subscription.endDate) : null
    if (!id || !startDate || !endDate) continue
    if (Number.isNaN(startDate.getTime()) || Number.isNaN(endDate.getTime())) continue
    if (endDate.getTime() <= startDate.getTime()) continue

    const planName = subscription.plan?.name || 'Subscription'
    const description = `${planName} · ${subscription.plan?.billingCycle || 'subscription'} · ${subscription.plan?.durationDays || ''} days`.trim()
    const autoRenew = Boolean(subscription.autoRenew)
    const reminderDate = new Date(endDate.getTime() - 24 * 60 * 60 * 1000)

    const candidates = [
      {
        uid: `subscription-${id}-start@recurringflex`,
        summary: `${planName} started`,
        description: `Start date for ${planName}. ${description}`,
        start: startDate
      },
      autoRenew
        ? {
            uid: `subscription-${id}-renewal@recurringflex`,
            summary: `${planName} renewal`,
            description: `${planName} is scheduled to renew. ${description}`,
            start: endDate
          }
        : {
            uid: `subscription-${id}-expiry@recurringflex`,
            summary: `${planName} expires`,
            description: `${planName} expires on this date. ${description}`,
            start: endDate
          },
      {
        uid: `subscription-${id}-expiry-reminder@recurringflex`,
        summary: `Reminder: ${planName} ${autoRenew ? 'renews' : 'expires'} tomorrow`,
        description: `Reminder one day before ${planName} ${autoRenew ? 'renewal' : 'expiry'}. ${description}`,
        start: reminderDate
      }
    ]

    for (const candidate of candidates) {
      const start = toIcsDate(candidate.start)
      if (!start || seenUids.has(candidate.uid)) continue
      seenUids.add(candidate.uid)
      events.push({ ...candidate, start })
    }
  }

  return events
}

export function buildIcs(subscriptions, now = new Date()) {
  const events = buildCalendarEvents(subscriptions)
  const stamp = toIcsDate(now)
  const lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//RecurringFlex//Subscription Calendar//EN',
    'CALSCALE:GREGORIAN',
    'METHOD:PUBLISH',
    'X-WR-CALNAME:RecurringFlex subscriptions'
  ]

  for (const event of events) {
    lines.push(
      'BEGIN:VEVENT',
      `UID:${event.uid}`,
      `DTSTAMP:${stamp}`,
      `DTSTART:${event.start}`,
      `SUMMARY:${escapeIcsText(event.summary)}`,
      `DESCRIPTION:${escapeIcsText(event.description)}`,
      'END:VEVENT'
    )
  }

  lines.push('END:VCALENDAR')
  return `${lines.map(foldLine).join('\r\n')}\r\n`
}

function addHoursToIcsDate(value, hours) {
  const match = /^(\d{4})(\d{2})(\d{2})T(\d{2})(\d{2})(\d{2})Z$/.exec(value)
  if (!match) return value
  const date = new Date(`${match[1]}-${match[2]}-${match[3]}T${match[4]}:${match[5]}:${match[6]}Z`)
  if (Number.isNaN(date.getTime())) return value
  return toIcsDate(new Date(date.getTime() + hours * 60 * 60 * 1000))
}

export function buildGoogleCalendarUrl(events) {
  const event = events.find(candidate => candidate.uid.includes('-renewal') || candidate.uid.includes('-expiry'))
    || events[0]
  if (!event?.start) return null

  const params = new URLSearchParams({
    action: 'TEMPLATE',
    text: event.summary,
    dates: `${event.start}/${addHoursToIcsDate(event.start, 1)}`,
    details: event.description,
    ctz: 'UTC'
  })
  return `https://calendar.google.com/calendar/render?${params.toString()}`
}

export function openGoogleCalendar(events) {
  const url = buildGoogleCalendarUrl(events)
  if (!url || typeof window === 'undefined') return false
  window.open(url, '_blank', 'noopener,noreferrer')
  return true
}

export function downloadIcs(subscriptions, filename = 'recurringflex-subscriptions.ics') {
  const events = buildCalendarEvents(subscriptions)
  if (events.length === 0) return false

  const blob = new Blob([buildIcs(subscriptions)], { type: 'text/calendar;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(url), 0)
  return true
}
