export function toIso(date) {
    const y = date.getFullYear()
    const m = String(date.getMonth() + 1).padStart(2, '0')
    const d = String(date.getDate()).padStart(2, '0')
    return `${y}-${m}-${d}`
}

export function fromIso(iso) {
    const [y, m, d] = iso.split('-').map(Number)
    return new Date(y, m - 1, d)
}

export function addDays(date, days) {
    const result = new Date(date)
    result.setDate(result.getDate() + days)
    return result
}

// "2026-12-14" → "luni, 14 decembrie"
export function formatLong(iso) {
    return fromIso(iso).toLocaleDateString('ro-RO', { weekday: 'long', day: 'numeric', month: 'long' })
}

// "08:00:00" → "08:00"
export function shortTime(time) {
    return time ? time.slice(0, 5) : ''
}

// "2026-12-15" → "15 dec. 2026"
export function formatShort(iso) {
    return fromIso(iso).toLocaleDateString('ro-RO', { day: 'numeric', month: 'short', year: 'numeric' })
}

// câte zile are intervalul, inclusiv capetele
export function daysBetween(fromIsoDate, toIsoDate) {
    const ms = fromIso(toIsoDate) - fromIso(fromIsoDate)
    return Math.round(ms / (24 * 60 * 60 * 1000)) + 1
}