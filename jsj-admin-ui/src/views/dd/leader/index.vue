<template>
  <div class="app-container dd-leader-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="团长姓名" prop="leaderName">
        <el-input v-model="queryParams.leaderName" placeholder="请输入团长姓名" clearable style="width: 160px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="登录账号" prop="userName">
        <el-input v-model="queryParams.userName" placeholder="请输入登录账号" clearable style="width: 160px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="手机号" prop="phone">
        <el-input v-model="queryParams.phone" placeholder="请输入手机号" clearable style="width: 160px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="状态" clearable style="width: 120px">
          <el-option v-for="dict in dd_common_status" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="openAdd" v-hasPermi="['dd:leader:add']">新增团长</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="leaderList" border>
      <el-table-column prop="leaderName" label="团长姓名" min-width="140" show-overflow-tooltip />
      <el-table-column prop="userName" label="登录账号" min-width="150" show-overflow-tooltip />
      <el-table-column prop="phone" label="手机号" width="140" align="center" />
      <el-table-column prop="pickupPointCount" label="所属自提点数量" width="130" align="center">
        <template #default="scope">
          <span>{{ scope.row.pickupPointCount ?? 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_common_status" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="创建时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.createTime ? parseTime(scope.row.createTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleDetail(scope.row)" v-hasPermi="['dd:leader:query']">详情</el-button>
          <el-button link type="primary" icon="Edit" @click="openEdit(scope.row)" v-hasPermi="['dd:leader:edit']">修改</el-button>
          <el-button
            v-if="scope.row.status === 1"
            link
            type="danger"
            icon="CircleClose"
            :loading="changingId === scope.row.id"
            @click="handleChangeStatus(scope.row, 0)"
            v-hasPermi="['dd:leader:status']"
          >停用</el-button>
          <el-button
            v-else
            link
            type="primary"
            icon="CircleCheck"
            :loading="changingId === scope.row.id"
            @click="handleChangeStatus(scope.row, 1)"
            v-hasPermi="['dd:leader:status']"
          >启用</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 新增/修改团长 -->
    <el-dialog :title="dialogMode === 'add' ? '新增团长' : '修改团长'" v-model="dialogVisible" width="520px" append-to-body class="dd-leader-dialog">
      <el-form ref="leaderFormRef" :model="form" label-width="90px" class="dialog-form">
        <el-form-item label="登录账号" required>
          <el-input v-model="form.userName" placeholder="2-30位字母、数字、下划线或中划线" maxlength="30" :disabled="dialogMode === 'edit'" />
        </el-form-item>
        <el-form-item v-if="dialogMode === 'add'" label="初始密码" required>
          <el-input v-model="form.password" type="password" show-password placeholder="6-20位初始密码" maxlength="20" />
        </el-form-item>
        <el-form-item label="团长姓名" required>
          <el-input v-model="form.leaderName" placeholder="请输入团长姓名" maxlength="64" />
        </el-form-item>
        <el-form-item label="手机号" required>
          <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" />
        </el-form-item>
        <div v-if="dialogMode === 'add'" class="tip">新增团长将同时创建后台账号并绑定「社区团长」角色，初始密码使用系统加密存储。</div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="submitting" @click="submitForm">确 定</el-button>
          <el-button :disabled="submitting" @click="dialogVisible = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 团长详情 -->
    <el-dialog title="团长详情" v-model="detailOpen" width="860px" append-to-body class="dd-leader-dialog">
      <div v-loading="detailLoading" class="detail-body">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="团长姓名">{{ detail.leaderName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="登录账号">{{ detail.userName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ detail.phone || '—' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <dict-tag :options="dd_common_status" :value="detail.status" />
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ detail.createTime ? parseTime(detail.createTime) : '—' }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ detail.updateTime ? parseTime(detail.updateTime) : '—' }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-section-title">所属自提点</div>
        <el-table v-if="detail.pickupPoints && detail.pickupPoints.length" :data="detail.pickupPoints" border size="small">
          <el-table-column prop="pointCode" label="编码" width="120" show-overflow-tooltip />
          <el-table-column prop="pointName" label="自提点名称" min-width="140" show-overflow-tooltip />
          <el-table-column prop="fullAddress" label="地址" min-width="180" show-overflow-tooltip />
          <el-table-column prop="contactName" label="联系人" width="90" />
          <el-table-column prop="contactPhone" label="联系电话" width="120" />
          <el-table-column label="状态" width="80" align="center">
            <template #default="scope">
              <dict-tag :options="dd_common_status" :value="scope.row.status" />
            </template>
          </el-table-column>
        </el-table>
        <div v-else class="detail-empty">暂无负责的自提点</div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="DdLeader">
import { listLeader, getLeader, addLeader, updateLeader, changeLeaderStatus } from '@/api/dd/leader'
import type { LeaderListVo, LeaderDetailVo, LeaderQueryParams } from '@/types/api/dd/leader'

const { proxy } = getCurrentInstance()
const { dd_common_status } = proxy.useDict('dd_common_status')

const leaderList = ref<LeaderListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const dialogVisible = ref<boolean>(false)
const dialogMode = ref<'add' | 'edit'>('add')
const submitting = ref<boolean>(false)
const changingId = ref<string>('')
const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<LeaderDetailVo>({})

const form = reactive({
  id: undefined as string | undefined,
  userName: '',
  password: '',
  leaderName: '',
  phone: ''
})

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    leaderName: undefined,
    userName: undefined,
    phone: undefined,
    status: undefined
  } as LeaderQueryParams
})
const { queryParams } = toRefs(data)

const phonePattern = /^1[3-9]\d{9}$/
const userNamePattern = /^[A-Za-z0-9_-]{2,30}$/

function getList() {
  loading.value = true
  listLeader(queryParams.value).then(response => {
    leaderList.value = response.rows || []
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
  handleQuery()
}

function resetForm() {
  form.id = undefined
  form.userName = ''
  form.password = ''
  form.leaderName = ''
  form.phone = ''
}

function openAdd() {
  resetForm()
  dialogMode.value = 'add'
  dialogVisible.value = true
}

function openEdit(row: LeaderListVo) {
  resetForm()
  form.id = row.id
  form.userName = row.userName || ''
  form.leaderName = row.leaderName || ''
  form.phone = row.phone || ''
  dialogMode.value = 'edit'
  dialogVisible.value = true
}

function submitForm() {
  if (submitting.value) return
  const leaderName = form.leaderName.trim()
  const phone = form.phone.trim()
  if (dialogMode.value === 'add') {
    const userName = form.userName.trim()
    if (!userNamePattern.test(userName)) {
      proxy.$modal.msgWarning('登录账号需为2-30位字母、数字、下划线或中划线')
      return
    }
    if (!form.password || form.password.length < 6 || form.password.length > 20) {
      proxy.$modal.msgWarning('初始密码长度需为6-20位')
      return
    }
  }
  if (!leaderName) {
    proxy.$modal.msgWarning('请输入团长姓名')
    return
  }
  if (!phonePattern.test(phone)) {
    proxy.$modal.msgWarning('请输入正确的手机号')
    return
  }
  submitting.value = true
  const request = dialogMode.value === 'add'
    ? addLeader({ userName: form.userName.trim(), password: form.password, leaderName, phone })
    : updateLeader({ id: form.id, leaderName, phone })
  request.then(() => {
    proxy.$modal.msgSuccess(dialogMode.value === 'add' ? '新增成功' : '修改成功')
    dialogVisible.value = false
    getList()
  }).catch(() => {
    // 请求异常已由全局拦截器提示
  }).finally(() => {
    submitting.value = false
  })
}

function handleDetail(row: LeaderListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  getLeader(row.id as string).then(response => {
    detail.value = response.data || {}
    detailLoading.value = false
  }).catch(() => {
    detailLoading.value = false
  })
}

function handleChangeStatus(row: LeaderListVo, status: number) {
  if (changingId.value) return
  const actionText = status === 1 ? '启用' : '停用'
  const message = status === 1
    ? '是否确认启用团长"' + row.leaderName + '"？启用后该团长可重新登录后台。'
    : '是否确认停用团长"' + row.leaderName + '"？停用后其后台账号将无法登录且已登录会话立即失效；若仍有启用中的自提点或未完成订单将无法停用。'
  proxy.$modal.confirm(message).then(() => {
    changingId.value = row.id as string
    return changeLeaderStatus({ id: row.id, status })
  }).then(() => {
    proxy.$modal.msgSuccess(actionText + '成功')
    getList()
  }).catch(() => {
    // 取消或请求异常
  }).finally(() => {
    changingId.value = ''
  })
}

getList()
</script>

<style lang="scss">
.dd-leader-page,
.dd-leader-dialog {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-leader-dialog .detail-body {
  max-height: 68vh;
  overflow-y: auto;
  padding-right: 4px;
}

.dd-leader-dialog .detail-section-title {
  margin: 16px 0 8px;
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-primary);
  border-left: 3px solid var(--el-color-primary);
  padding-left: 8px;
  line-height: 1.2;
}

.dd-leader-dialog .detail-empty {
  color: var(--el-text-color-placeholder);
  font-size: 13px;
}

.dd-leader-dialog .dialog-form .tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
  padding-left: 90px;
}
</style>
