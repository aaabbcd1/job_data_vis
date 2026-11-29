export function formatNumber(value) {
  if (value == null) return '—'
  return Number(value).toLocaleString('zh-CN')
}

export function formatMoney(value) {
  if (value == null) return '—'
  if (value >= 10000) {
    return `${(value / 10000).toFixed(1).replace(/\.0$/, '')} 万`
  }
  return `${Number(value).toLocaleString('zh-CN')} 元`
}

export function formatPercent(value, digits = 1) {
  if (value == null) return '—'
  return `${(Number(value) * 100).toFixed(digits)}%`
}

export function formatDateTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 19)
}
