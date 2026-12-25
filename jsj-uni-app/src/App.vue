<script>
import { useUserStore } from '@/store/modules/user'

export default {
  onLaunch() {
    // 应用启动：若已有本地 token，拉当前用户并建立 IM 长连接
    const userStore = useUserStore()
    userStore.bootstrap()
  },
  onShow() {},
  onHide() {}
}
</script>

<style>
page {
  background-color: #f8f8f8;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}
</style>
