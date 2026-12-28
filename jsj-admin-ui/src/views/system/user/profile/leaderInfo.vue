<template>
   <div>
      <el-descriptions title="团长业务档案（只读）" :column="2" border size="small">
         <el-descriptions-item label="登录账号">{{ leaderProfile?.userName || user.userName || '—' }}</el-descriptions-item>
         <el-descriptions-item label="团长姓名">{{ leaderProfile?.leaderName || '—' }}</el-descriptions-item>
         <el-descriptions-item label="联系电话">{{ leaderProfile?.phone || '—' }}</el-descriptions-item>
         <el-descriptions-item label="所属自提点">
            <template v-if="pickupPoints.length > 0">
               <div v-for="point in pickupPoints" :key="String(point.id)" class="pickup-line">
                  <span>{{ point.pointName || '未命名自提点' }}</span>
                  <span class="pickup-status" :class="point.status === 1 ? 'on' : 'off'">{{ point.status === 1 ? '启用' : '停用' }}</span>
                  <span v-if="point.fullAddress" class="pickup-address">{{ point.fullAddress }}</span>
               </div>
            </template>
            <span v-else>—</span>
         </el-descriptions-item>
         <el-descriptions-item label="账号状态">
            <el-tag :type="user.status === '0' ? 'success' : 'danger'" size="small">{{ user.status === '0' ? '正常' : '停用' }}</el-tag>
         </el-descriptions-item>
         <el-descriptions-item label="团长状态">
            <el-tag :type="leaderProfile?.status === 1 ? 'success' : 'info'" size="small">{{ leaderProfile?.status === 1 ? '启用' : '停用' }}</el-tag>
         </el-descriptions-item>
         <el-descriptions-item label="所属角色">{{ roleGroup || '社区团长' }}</el-descriptions-item>
      </el-descriptions>

      <el-alert
         class="leader-tip"
         type="info"
         :closable="false"
         show-icon
         title="团长姓名、业务联系电话、自提点归属、账号状态及角色权限由平台管理员统一维护；个人中心可修改头像、邮箱、性别与登录密码。"
      />

      <el-form ref="leaderFormRef" :model="form" :rules="rules" label-width="80px" class="leader-form">
         <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" maxlength="50" placeholder="请输入邮箱（选填）" />
         </el-form-item>
         <el-form-item label="性别">
            <el-radio-group v-model="form.sex">
               <el-radio value="0">男</el-radio>
               <el-radio value="1">女</el-radio>
               <el-radio value="2">保密</el-radio>
            </el-radio-group>
         </el-form-item>
         <el-form-item>
            <el-button type="primary" :loading="submitting" :disabled="submitting" @click="submit">保存</el-button>
         </el-form-item>
      </el-form>
   </div>
</template>

<script setup lang="ts">
import { updateUserProfile } from "@/api/system/user"
import type { SysUser, LeaderProfileInfo } from '@/types/api/system/user'

interface Props {
   user?: SysUser
   leaderProfile?: LeaderProfileInfo
   roleGroup?: string
}

const props = defineProps<Props>()
const { proxy } = getCurrentInstance() as any

const submitting = ref<boolean>(false)
const form = reactive<{ email: string; sex: string }>({
   email: '',
   sex: ''
})

const pickupPoints = computed(() => (props.leaderProfile && props.leaderProfile.pickupPoints) || [])

const rules = {
   email: [{ type: 'email', message: '请输入正确的邮箱地址', trigger: ['blur', 'change'] }]
}

/** 回显当前登录团长可修改的个人信息 */
watch(() => props.user, (user: SysUser) => {
   if (user) {
      form.email = user.email || ''
      form.sex = user.sex || ''
   }
}, { immediate: true })

/** 仅提交可修改字段，业务档案字段由后端强制忽略 */
function submit() {
   if (submitting.value) return
   proxy.$refs.leaderFormRef.validate((valid: boolean) => {
      if (!valid) return
      submitting.value = true
      updateUserProfile({ email: form.email.trim(), sex: form.sex } as SysUser).then(() => {
         proxy.$modal.msgSuccess('修改成功')
         if (props.user) {
            props.user.email = form.email.trim()
            props.user.sex = form.sex as '0' | '1' | '2'
         }
      }).catch(() => {
         // 请求异常已由全局拦截器提示
      }).finally(() => {
         submitting.value = false
      })
   })
}
</script>

<style scoped>
.pickup-line {
   display: flex;
   flex-wrap: wrap;
   align-items: center;
   gap: 8px;
   line-height: 1.6;
}

.pickup-status {
   padding: 0 6px;
   font-size: 12px;
   border-radius: 3px;
}

.pickup-status.on {
   color: #529b2e;
   background-color: #f0f9eb;
}

.pickup-status.off {
   color: #909399;
   background-color: #f4f4f5;
}

.pickup-address {
   color: #909399;
   font-size: 12px;
}

.leader-tip {
   margin: 16px 0;
}

.leader-form {
   max-width: 520px;
}
</style>
