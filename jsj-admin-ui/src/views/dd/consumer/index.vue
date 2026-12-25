<template>
  <div class="app-container dd-consumer-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="用户ID" prop="userId">
        <el-input
          v-model="queryParams.userId"
          placeholder="请输入用户ID"
          clearable
          style="width: 170px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="用户昵称" prop="nickname">
        <el-input
          v-model="queryParams.nickname"
          placeholder="请输入用户昵称"
          clearable
          style="width: 170px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="手机号" prop="phone">
        <el-input
          v-model="queryParams.phone"
          placeholder="请输入手机号"
          clearable
          style="width: 170px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="注册来源" prop="sourceType">
        <el-select v-model="queryParams.sourceType" placeholder="注册来源" clearable style="width: 140px">
          <el-option
            v-for="dict in dd_user_source_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="用户状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="用户状态" clearable style="width: 120px">
          <el-option
            v-for="dict in dd_common_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="注册时间" prop="dateRange">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          style="width: 240px"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="consumerList" border>
      <el-table-column label="头像" width="80" align="center">
        <template #default="scope">
          <el-avatar v-if="scope.row.avatar" :size="40" :src="resolveImageUrl(scope.row.avatar)" />
          <el-avatar v-else :size="40" class="avatar-placeholder">{{ avatarText(scope.row.nickname) }}</el-avatar>
        </template>
      </el-table-column>
      <el-table-column prop="nickname" label="用户昵称" min-width="160" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ scope.row.nickname || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" width="140" align="center">
        <template #default="scope">
          <span>{{ scope.row.phone || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="注册来源" width="120" align="center">
        <template #default="scope">
          <dict-tag :options="dd_user_source_type" :value="scope.row.sourceType" />
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.registerTime ? parseTime(scope.row.registerTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="最后活跃时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.lastActiveTime ? parseTime(scope.row.lastActiveTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="账号状态" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_common_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="View"
            @click="handleDetail(scope.row)"
            v-hasPermi="['dd:consumer:query']"
          >详情</el-button>
          <el-button
            v-if="scope.row.status === 1"
            link
            type="danger"
            icon="CircleClose"
            :loading="changingId === scope.row.id"
            @click="handleChangeStatus(scope.row, 0)"
            v-hasPermi="['dd:consumer:status']"
          >停用</el-button>
          <el-button
            v-else
            link
            type="primary"
            icon="CircleCheck"
            :loading="changingId === scope.row.id"
            @click="handleChangeStatus(scope.row, 1)"
            v-hasPermi="['dd:consumer:status']"
          >启用</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 消费者详情（只读） -->
    <el-dialog title="消费者详情" v-model="detailOpen" width="760px" append-to-body class="dd-consumer-dialog">
      <div v-loading="detailLoading" class="detail-body">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="用户ID">{{ detail.id || '—' }}</el-descriptions-item>
          <el-descriptions-item label="头像">
            <el-avatar v-if="detail.avatar" :size="40" :src="resolveImageUrl(detail.avatar)" />
            <el-avatar v-else :size="40" class="avatar-placeholder">{{ avatarText(detail.nickname) }}</el-avatar>
          </el-descriptions-item>
          <el-descriptions-item label="用户昵称">{{ detail.nickname || '—' }}</el-descriptions-item>
          <el-descriptions-item label="个人简介">{{ detail.bio || '—' }}</el-descriptions-item>
          <el-descriptions-item label="手机号（脱敏）">{{ detail.phone || '—' }}</el-descriptions-item>
          <el-descriptions-item label="注册来源">
            <dict-tag :options="dd_user_source_type" :value="detail.sourceType" />
          </el-descriptions-item>
          <el-descriptions-item label="注册时间">{{ detail.registerTime ? parseTime(detail.registerTime) : '—' }}</el-descriptions-item>
          <el-descriptions-item label="最后活跃时间">{{ detail.lastActiveTime ? parseTime(detail.lastActiveTime) : '—' }}</el-descriptions-item>
          <el-descriptions-item label="账号状态">
            <dict-tag :options="dd_common_status" :value="detail.status" />
          </el-descriptions-item>
        </el-descriptions>

        <div class="detail-section-title">常用自提点</div>
        <el-descriptions v-if="detail.pickupPoint" :column="2" border size="small">
          <el-descriptions-item label="自提点名称">{{ detail.pickupPoint.pointName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="自提点编码">{{ detail.pickupPoint.pointCode || '—' }}</el-descriptions-item>
          <el-descriptions-item label="地址" :span="2">{{ pickupAddress }}</el-descriptions-item>
          <el-descriptions-item label="联系人">{{ detail.pickupPoint.contactName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ detail.pickupPoint.contactPhone || '—' }}</el-descriptions-item>
          <el-descriptions-item label="营业时间">{{ detail.pickupPoint.businessHours || '—' }}</el-descriptions-item>
          <el-descriptions-item label="自提点状态">
            <dict-tag :options="dd_common_status" :value="detail.pickupPoint.status" />
          </el-descriptions-item>
        </el-descriptions>
        <div v-else class="detail-empty">未设置常用自提点</div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="DdConsumer">
import { listConsumer, getConsumer, changeConsumerStatus } from '@/api/dd/consumer'
import type { ConsumerListVo, ConsumerDetailVo, ConsumerQueryParams } from '@/types/api/dd/consumer'

const { proxy } = getCurrentInstance()
const { dd_user_source_type, dd_common_status } = proxy.useDict('dd_user_source_type', 'dd_common_status')

const consumerList = ref<ConsumerListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const dateRange = ref<string[]>([])
const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<ConsumerDetailVo>({})
const changingId = ref<string>('')
const baseUrl = import.meta.env.VITE_APP_BASE_API

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    userId: undefined,
    nickname: undefined,
    phone: undefined,
    sourceType: undefined,
    status: undefined,
    beginTime: undefined,
    endTime: undefined
  } as ConsumerQueryParams
})
const { queryParams } = toRefs(data)

const pickupAddress = computed(() => {
  const point = detail.value.pickupPoint
  if (!point) return '—'
  const region = [point.province, point.city, point.district].filter(Boolean).join('')
  const address = point.address || ''
  const full = (region + address).trim()
  return full || '—'
})

/** 图片相对路径拼接接口前缀 */
function resolveImageUrl(url?: string) {
  if (!url) return ''
  if (/^https?:\/\//.test(url)) return url
  return baseUrl + url
}

/** 无头像时的占位文字 */
function avatarText(nickname?: string) {
  const text = (nickname || '').trim()
  return text ? text.slice(0, 1) : '用'
}

/** 组装注册时间范围条件 */
function applyDateRange() {
  if (dateRange.value && dateRange.value.length === 2) {
    queryParams.value.beginTime = dateRange.value[0] + ' 00:00:00'
    queryParams.value.endTime = dateRange.value[1] + ' 23:59:59'
  } else {
    queryParams.value.beginTime = undefined
    queryParams.value.endTime = undefined
  }
}

/** 查询消费者列表 */
function getList() {
  applyDateRange()
  loading.value = true
  listConsumer(queryParams.value).then(response => {
    consumerList.value = response.rows || []
    total.value = response.total || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

function resetQuery() {
  proxy.resetForm('queryRef')
  dateRange.value = []
  handleQuery()
}

/** 查看详情 */
function handleDetail(row: ConsumerListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  getConsumer(row.id as string).then(response => {
    detail.value = response.data || {}
    detailLoading.value = false
  }).catch(() => {
    detailLoading.value = false
  })
}

/** 启用/停用消费者账号 */
function handleChangeStatus(row: ConsumerListVo, status: number) {
  if (changingId.value) return
  const actionText = status === 1 ? '启用' : '停用'
  const message = status === 1
    ? '是否确认启用消费者"' + (row.nickname || row.id) + '"的账号？启用后该消费者可重新登录。'
    : '是否确认停用消费者"' + (row.nickname || row.id) + '"的账号？停用后该消费者将无法登录，已登录会话会立即失效。'
  proxy.$modal.confirm(message).then(() => {
    changingId.value = row.id as string
    return changeConsumerStatus({ userId: row.id, status })
  }).then(() => {
    proxy.$modal.msgSuccess(actionText + '成功')
    getList()
  }).catch(() => {
    // 取消或请求异常（异常已由全局拦截器提示）
  }).finally(() => {
    changingId.value = ''
  })
}

getList()
</script>

<style lang="scss">
.dd-consumer-page,
.dd-consumer-dialog {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-consumer-page .avatar-placeholder {
  background-color: var(--el-fill-color-darker);
  color: var(--el-text-color-secondary);
  font-size: 14px;
}

.dd-consumer-dialog .detail-body {
  max-height: 68vh;
  overflow-y: auto;
  padding-right: 4px;
}

.dd-consumer-dialog .detail-section-title {
  margin: 16px 0 8px;
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-primary);
  border-left: 3px solid var(--el-color-primary);
  padding-left: 8px;
  line-height: 1.2;
}

.dd-consumer-dialog .detail-empty {
  color: var(--el-text-color-placeholder);
  font-size: 13px;
}
</style>
