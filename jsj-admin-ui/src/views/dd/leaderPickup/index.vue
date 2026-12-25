<template>
  <div class="app-container dd-leader-pickup-page">
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <span class="page-tip">仅展示当前账号负责的自提点，可维护联系人、联系电话及营业时间</span>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" :search="false" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="pickupList" border>
      <el-table-column prop="pointName" label="自提点名称" min-width="150" show-overflow-tooltip />
      <el-table-column prop="fullAddress" label="地址" min-width="220" show-overflow-tooltip />
      <el-table-column prop="contactName" label="联系人" width="100" show-overflow-tooltip />
      <el-table-column prop="contactPhone" label="联系电话" width="130" align="center" />
      <el-table-column prop="businessHours" label="营业时间" width="140" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.businessHours || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="scope">
          <dict-tag :options="dd_common_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="Edit"
            @click="openEdit(scope.row)"
            v-hasPermi="['dd:leaderPickup:edit']"
          >编辑联系方式</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 编辑联系方式（仅联系人、联系电话、营业时间） -->
    <el-dialog title="编辑自提点联系方式" v-model="dialogVisible" width="520px" append-to-body class="dd-leader-pickup-dialog">
      <el-form ref="pickupFormRef" :model="form" label-width="96px" class="dialog-form">
        <el-form-item label="自提点名称">
          <span class="readonly-text">{{ currentRow.pointName || '—' }}</span>
        </el-form-item>
        <el-form-item label="地址">
          <span class="readonly-text">{{ currentRow.fullAddress || '—' }}</span>
        </el-form-item>
        <el-form-item label="联系人" required>
          <el-input v-model="form.contactName" placeholder="请输入联系人" maxlength="64" />
        </el-form-item>
        <el-form-item label="联系电话" required>
          <el-input v-model="form.contactPhone" placeholder="请输入联系电话" maxlength="11" />
        </el-form-item>
        <el-form-item label="营业时间">
          <el-input v-model="form.businessHours" placeholder="如 07:00-21:00" maxlength="128" />
        </el-form-item>
        <div class="tip">仅允许维护联系人、联系电话及营业时间，负责人、编码、地址及启停状态由平台管理员维护。</div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="submitting" @click="submitForm">确 定</el-button>
          <el-button :disabled="submitting" @click="dialogVisible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="DdLeaderPickupPoint">
import { listLeaderPickupPoints, updateLeaderPickupPoint } from '@/api/dd/pickup'
import type { PickupPointListVo } from '@/types/api/dd/pickup'

const { proxy } = getCurrentInstance()
const { dd_common_status } = proxy.useDict('dd_common_status')

const pickupList = ref<PickupPointListVo[]>([])
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const dialogVisible = ref<boolean>(false)
const submitting = ref<boolean>(false)
const currentRow = ref<PickupPointListVo>({})

const form = reactive({
  contactName: '',
  contactPhone: '',
  businessHours: ''
})

const phonePattern = /^1[3-9]\d{9}$/

function getList() {
  loading.value = true
  listLeaderPickupPoints().then(response => {
    pickupList.value = response.data || []
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function openEdit(row: PickupPointListVo) {
  currentRow.value = row
  form.contactName = row.contactName || ''
  form.contactPhone = row.contactPhone || ''
  form.businessHours = row.businessHours || ''
  dialogVisible.value = true
}

function submitForm() {
  if (submitting.value) return
  const contactName = form.contactName.trim()
  const contactPhone = form.contactPhone.trim()
  if (!contactName) {
    proxy.$modal.msgWarning('请输入联系人')
    return
  }
  if (!phonePattern.test(contactPhone)) {
    proxy.$modal.msgWarning('请输入正确的联系电话')
    return
  }
  submitting.value = true
  updateLeaderPickupPoint({
    pickupPointId: currentRow.value.id,
    contactName,
    contactPhone,
    businessHours: form.businessHours.trim()
  }).then(() => {
    proxy.$modal.msgSuccess('保存成功')
    dialogVisible.value = false
    getList()
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    submitting.value = false
  })
}

getList()
</script>

<style lang="scss">
.dd-leader-pickup-page,
.dd-leader-pickup-dialog {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-leader-pickup-page .page-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 32px;
}

.dd-leader-pickup-dialog .readonly-text {
  color: var(--el-text-color-regular);
}

.dd-leader-pickup-dialog .dialog-form .tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
  padding-left: 96px;
}
</style>
