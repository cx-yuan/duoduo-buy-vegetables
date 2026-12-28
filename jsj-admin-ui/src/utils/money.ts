/**
 * 金额展示与转换工具（统一整数分；后端金额字段以字符串传输避免 JavaScript 精度丢失）
 */
export const MAX_PRICE_YUAN = 999999.99
export const MAX_PRICE_CENT = 99999999

function normalizeCentString(cent?: number | string | null): string | null {
  if (cent === null || cent === undefined || cent === '') return null
  let text = String(cent).trim()
  if (!/^-?\d+$/.test(text)) {
    const num = Number(text)
    if (!Number.isFinite(num)) return null
    text = String(Math.round(num))
  }
  const negative = text.startsWith('-')
  let digits = (negative ? text.slice(1) : text).replace(/^0+(?=\d)/, '')
  if (!digits) digits = '0'
  return (negative && digits !== '0' ? '-' : '') + digits
}

/** 分转元展示（字符串整数运算，避免大额金额精度丢失） */
export function formatCent(cent?: number | string | null): string {
  const normalized = normalizeCentString(cent)
  if (normalized === null) return '—'
  const negative = normalized.startsWith('-')
  const digits = negative ? normalized.slice(1) : normalized
  const padded = digits.padStart(3, '0')
  const yuan = padded.slice(0, -2)
  const fen = padded.slice(-2)
  return (negative ? '-¥' : '¥') + yuan + '.' + fen
}

/** 元转分（字符串方式避免浮点误差） */
export function yuanToCent(value?: number | string | null): number | undefined {
  if (value === undefined || value === null || value === '') return undefined
  const text = String(value).trim()
  if (!/^\d+(\.\d{1,2})?$/.test(text)) {
    const num = Number(text)
    if (!Number.isFinite(num)) return undefined
    return Math.round(num * 100)
  }
  const [intPart, decPart = ''] = text.split('.')
  const cents = Number(intPart) * 100 + Number((decPart + '00').slice(0, 2))
  return Number.isSafeInteger(cents) ? cents : undefined
}
