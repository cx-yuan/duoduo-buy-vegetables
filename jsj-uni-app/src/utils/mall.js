import config from '@/config'

const KNOWN_PROXY_PREFIXES = ['/dev-api', '/prod-api', '/stage-api']

function stripProxyPrefix(path) {
  if (!path) return path
  for (const prefix of KNOWN_PROXY_PREFIXES) {
    if (path.startsWith(prefix + '/profile/')) {
      return path.substring(prefix.length)
    }
  }
  return path
}

/**
 * 规范化资源地址为统一相对路径：
 * - 相对地址去掉历史 /dev-api、/prod-api、/stage-api 等已知代理前缀
 * - 绝对地址仅当路径为「已知代理前缀 + /profile/...」时还原为相对路径，其余（如外部图片）保持原样
 */
export function normalizeResourcePath(path) {
  if (!path) return ''
  const value = String(path).trim()
  if (!value) return ''
  if (/^(https?:)?\/\//i.test(value) || value.startsWith('data:') || value.startsWith('blob:')) {
    const match = /^(?:https?:)?\/\/[^/]+(\/.*)$/i.exec(value)
    if (match) {
      const pathname = match[1]
      const stripped = stripProxyPrefix(pathname)
      if (stripped !== pathname && stripped.startsWith('/profile/')) return stripped
    }
    return value
  }
  let result = stripProxyPrefix(value)
  if (result.startsWith('profile/')) result = '/' + result
  return result
}

/**
 * 解析图片等静态资源地址
 *
 * 数据库保存的是管理端上传后的相对访问路径（如 /profile/upload/2026/12/25/xxx.png），
 * 消费者端服务（jsj-mini）不提供 /profile 静态资源，必须使用独立配置的资源服务地址
 * （config.resourceUrl，指向管理端 jsj-admin 或统一资源网关）拼接，不能拼接到接口 baseUrl；
 * 已是绝对地址（含已拼接 resourceUrl 的地址）时不重复拼接域名。
 *
 * @param {string} path 相对路径或完整地址
 * @returns {string} 可直接用于 image/src 的地址
 */
export function resolveResourceUrl(path) {
  if (!path) return ''
  const value = normalizeResourcePath(path)
  if (!value) return ''
  if (/^(https?:)?\/\//i.test(value) || value.startsWith('data:') || value.startsWith('blob:')) {
    return value
  }
  const base = (config.resourceUrl || '').replace(/\/+$/, '')
  const relative = value.startsWith('/') ? value : '/' + value
  return base ? base + relative : relative
}

/**
 * 转换富文本 HTML 中的图片地址：统一解析为消费者端可访问的资源地址
 * 仅处理 <img src="...">，不影响普通商品图片、分类图标、轮播图等其他字段
 */
export function normalizeRichTextImages(html) {
  if (!html) return ''
  return String(html).replace(/(<img\b[^>]*?\bsrc\s*=\s*)(["'])(.*?)\2/gi, (match, prefix, quote, src) => {
    const resolved = resolveResourceUrl(src)
    if (!resolved) return match
    return prefix + quote + resolved + quote
  })
}

/** 分转元展示（保留两位小数） */
export function formatPrice(cent) {
  if (cent === null || cent === undefined || isNaN(Number(cent))) return '¥--'
  return '¥' + (Number(cent) / 100).toFixed(2)
}

/** 价格展示：单价格或真实价格区间（多规格商品按启用SKU最低价~最高价展示） */
export function formatPriceRange(minCent, maxCent) {
  if (minCent === null || minCent === undefined) return '¥--'
  if (maxCent === null || maxCent === undefined || Number(minCent) === Number(maxCent)) {
    return formatPrice(minCent)
  }
  return formatPrice(minCent) + ' ~ ' + formatPrice(maxCent)
}

/** 时间展示：后端已返回 yyyy-MM-dd HH:mm:ss，按需截取到分钟/日期 */
export function formatTime(value, mode = 'full') {
  if (!value) return ''
  const text = String(value).replace('T', ' ')
  if (mode === 'date') return text.slice(0, 10)
  if (mode === 'minute') return text.slice(0, 16)
  return text
}

/** 储存类型文案 */
export function storageTypeText(type) {
  const map = { 0: '未指定', 1: '常温', 2: '冷藏', 3: '冷冻' }
  return map[type] || ''
}
