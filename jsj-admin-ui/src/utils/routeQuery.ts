import { watch } from 'vue'
import { useRoute } from 'vue-router'

/** 读取路由查询参数的单值字符串（数组取第一项，缺失返回空串） */
export function queryValue(query: Record<string, any> | undefined, key: string): string {
  const raw = query ? query[key] : undefined
  if (Array.isArray(raw)) {
    return raw.length ? String(raw[0]) : ''
  }
  return raw === undefined || raw === null ? '' : String(raw)
}

/**
 * KeepAlive 列表页路由查询参数联动：
 * - 仅当当前路由路径与页面自身路径一致时才处理，避免离开页面后（缓存实例仍存活）的 watcher 影响其他页面；
 * - 初次挂载不触发（由页面初始化自行应用查询参数并加载），避免重复请求；
 * - 从其他页面携带查询参数再次进入（fullPath 变化）时调用 applyQuery 应用筛选，返回 true 后执行 reload。
 */
export function useRouteQuerySync(
  ownPath: string,
  applyQuery: (query: Record<string, any>) => boolean,
  reload: () => void
): void {
  const route = useRoute()
  watch(
    () => route.fullPath,
    () => {
      if (route.path !== ownPath) return
      if (applyQuery((route.query || {}) as Record<string, any>)) {
        reload()
      }
    }
  )
}
