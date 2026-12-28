import DOMPurify from 'dompurify'

/**
 * 管理端富文本工具：统一处理富文本净化与图片资源地址解析
 *
 * - 数据库存储统一的相对资源路径（/profile/...）
 * - 管理端编辑/预览时相对路径拼接 VITE_APP_BASE_API（/dev-api 代理）以便正确显示
 * - 兼容历史数据中的 /dev-api、/prod-api、/stage-api 等代理前缀
 * - 绝对地址（外部图片）保持原样，不重复拼接域名或路径
 */

const baseUrl = (import.meta.env.VITE_APP_BASE_API as string) || ''
const KNOWN_PROXY_PREFIXES = ['/dev-api', '/prod-api', '/stage-api']

const DOMPURIFY_CONFIG = {
  FORBID_TAGS: ['script', 'style', 'iframe', 'object', 'embed', 'form'],
  FORBID_ATTR: ['onerror', 'onload', 'onclick', 'onmouseover', 'onfocus', 'onblur']
}

function stripProxyPrefix(path: string): string {
  if (!path) return path
  for (const prefix of KNOWN_PROXY_PREFIXES) {
    if (path.startsWith(prefix + '/profile/')) {
      return path.substring(prefix.length)
    }
  }
  return path
}

/** 规范化为统一相对资源路径（去掉已知代理前缀；外部绝对地址保持原样） */
export function normalizeResourcePath(url?: string): string {
  if (!url) return ''
  const value = String(url).trim()
  if (!value) return ''
  if (/^(https?:)?\/\//i.test(value) || value.startsWith('data:') || value.startsWith('blob:')) {
    const match = /^(?:https?:)?\/\/[^/]+(\/.*)$/i.exec(value)
    if (match) {
      const path = match[1]
      const stripped = stripProxyPrefix(path)
      if (stripped !== path && stripped.startsWith('/profile/')) return stripped
    }
    return value
  }
  let result = stripProxyPrefix(value)
  if (result.startsWith('profile/')) result = '/' + result
  return result
}

/** 管理端展示/编辑时解析图片地址：相对路径拼接 VITE_APP_BASE_API，绝对地址不重复拼接 */
export function resolveAdminResourceUrl(url?: string): string {
  if (!url) return ''
  const normalized = normalizeResourcePath(url)
  if (!normalized) return ''
  if (/^(https?:)?\/\//i.test(normalized) || normalized.startsWith('data:') || normalized.startsWith('blob:')) {
    return normalized
  }
  if (baseUrl && normalized.startsWith(baseUrl + '/')) return normalized
  return baseUrl + (normalized.startsWith('/') ? normalized : '/' + normalized)
}

function transformImgSrc(html: string, resolve: (src: string) => string): string {
  if (!html) return ''
  const container = document.createElement('div')
  container.innerHTML = html
  container.querySelectorAll('img').forEach((img) => {
    const src = img.getAttribute('src')
    if (!src) return
    const next = resolve(src)
    if (next) img.setAttribute('src', next)
  })
  return container.innerHTML
}

/** 管理端预览/编辑回显：净化并解析富文本图片地址 */
export function prepareRichTextForAdmin(html?: string): string {
  if (!html) return ''
  const sanitized = DOMPurify.sanitize(html, DOMPURIFY_CONFIG)
  return transformImgSrc(sanitized, (src) => resolveAdminResourceUrl(src))
}

/** 管理端保存前：将编辑器中的图片地址还原为统一相对资源路径 */
export function prepareRichTextForSave(html?: string): string {
  if (!html) return ''
  return transformImgSrc(html, (src) => normalizeResourcePath(src))
}
