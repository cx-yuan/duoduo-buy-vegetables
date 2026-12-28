<template>
  <div class="app-container dashboard-index">
    <PlatformDashboard v-if="isPlatformAdmin" :key="dashboardKey('platform')" />
    <LeaderDashboard v-else-if="isCommunityLeader" :key="dashboardKey('leader')" />
    <el-card v-else shadow="never" class="no-role-card">
      <el-empty description="当前账号未配置平台管理员或社区团长角色，暂无法展示工作台">
        <template #extra>
          <span class="no-role-tip">如需使用工作台，请联系平台管理员配置对应角色权限</span>
        </template>
      </el-empty>
    </el-card>
  </div>
</template>

<script setup lang="ts" name="Index">
import { computed } from 'vue'
import { useUserStore } from '@/store/modules/user'
import PlatformDashboard from '@/views/dashboard/PlatformDashboard.vue'
import LeaderDashboard from '@/views/dashboard/LeaderDashboard.vue'

const userStore = useUserStore()

const roles = computed<string[]>(() => (userStore.roles || []).map((role: any) => String(role)))

// 超级管理员（admin）与平台管理员展示平台运营工作台；社区团长展示社区自提工作台
const isPlatformAdmin = computed(() => roles.value.includes('platform_admin') || roles.value.includes('admin'))
const isCommunityLeader = computed(() => roles.value.includes('community_leader'))

// 角色或登录账号变化时重新挂载对应工作台组件，避免旧角色请求/状态残留
const dashboardKey = (type: string) => `${type}-${userStore.id || ''}-${roles.value.join(',')}`
</script>

<style scoped>
.dashboard-index {
  background-color: #f5f7f5;
  min-height: calc(100vh - 84px);
}

.no-role-card {
  border: 1px solid #e6efe8;
  border-radius: 10px;
}

.no-role-tip {
  font-size: 13px;
  color: #84938a;
}
</style>
