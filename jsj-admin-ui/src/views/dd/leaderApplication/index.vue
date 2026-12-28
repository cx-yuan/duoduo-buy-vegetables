<template>
  <div class="app-container dd-leader-application-page">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="申请人" prop="applicantName">
        <el-input
          v-model="queryParams.applicantName"
          placeholder="请输入申请人姓名"
          clearable
          style="width: 160px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="手机号" prop="phone">
        <el-input
          v-model="queryParams.phone"
          placeholder="请输入手机号"
          clearable
          style="width: 160px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="自提点名称" prop="pointName">
        <el-input
          v-model="queryParams.pointName"
          placeholder="请输入拟经营自提点名称"
          clearable
          style="width: 180px"
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="审核状态" prop="auditStatus">
        <el-select v-model="queryParams.auditStatus" placeholder="审核状态" clearable style="width: 120px">
          <el-option
            v-for="dict in dd_leader_audit_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="申请时间" prop="dateRange">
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

    <el-table v-loading="loading" :data="applicationList" border>
      <el-table-column prop="applicantName" label="申请人" min-width="110" show-overflow-tooltip />
      <el-table-column prop="phone" label="联系方式" width="130" align="center" />
      <el-table-column prop="pointName" label="拟经营自提点" min-width="160" show-overflow-tooltip />
      <el-table-column label="所在地区" min-width="180" show-overflow-tooltip>
        <template #default="scope">
          <span>{{ formatRegion(scope.row) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="申请时间" width="165" align="center">
        <template #default="scope">
          <span>{{ scope.row.createTime ? parseTime(scope.row.createTime) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="审核状态" width="100" align="center">
        <template #default="scope">
          <dict-tag :options="dd_leader_audit_status" :value="scope.row.auditStatus" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="230" align="center" fixed="right" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            link
            type="primary"
            icon="View"
            @click="handleDetail(scope.row)"
            v-hasPermi="['dd:leaderApplication:query']"
          >详情</el-button>
          <el-button
            v-if="scope.row.auditStatus === 0"
            link
            type="primary"
            icon="CircleCheck"
            @click="openApprove(scope.row)"
            v-hasPermi="['dd:leaderApplication:audit']"
          >通过</el-button>
          <el-button
            v-if="scope.row.auditStatus === 0"
            link
            type="danger"
            icon="CircleClose"
            @click="openReject(scope.row)"
            v-hasPermi="['dd:leaderApplication:audit']"
          >拒绝</el-button>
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

    <!-- 申请详情（只读） -->
    <el-dialog title="申请详情" v-model="detailOpen" width="880px" append-to-body class="dd-leader-application-dialog">
      <div v-loading="detailLoading" class="detail-body">
        <div class="detail-section-title">申请信息</div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="申请人">{{ detail.applicantName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ detail.phone || '—' }}</el-descriptions-item>
          <el-descriptions-item label="拟经营自提点">{{ detail.pointName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="所在地区">{{ formatRegion(detail) }}</el-descriptions-item>
          <el-descriptions-item label="详细地址" :span="2">{{ detail.address || '—' }}</el-descriptions-item>
          <el-descriptions-item label="申请时间">{{ detail.createTime ? parseTime(detail.createTime) : '—' }}</el-descriptions-item>
          <el-descriptions-item label="审核状态">
            <dict-tag :options="dd_leader_audit_status" :value="detail.auditStatus" />
          </el-descriptions-item>
          <el-descriptions-item label="申请说明" :span="2">{{ detail.applyRemark || '—' }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-section-title">消费者信息</div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="用户昵称">{{ detail.consumer?.nickname || '—' }}</el-descriptions-item>
          <el-descriptions-item label="账号手机号">{{ detail.consumer?.phone || '—' }}</el-descriptions-item>
          <el-descriptions-item label="账号状态">
            <dict-tag v-if="detail.consumer && detail.consumer.status !== undefined" :options="dd_common_status" :value="detail.consumer.status" />
            <span v-else>—</span>
          </el-descriptions-item>
          <el-descriptions-item label="注册时间">
            {{ detail.consumer?.registerTime ? parseTime(detail.consumer.registerTime) : '—' }}
          </el-descriptions-item>
          <el-descriptions-item label="最后活跃时间" :span="2">
            {{ detail.consumer?.lastActiveTime ? parseTime(detail.consumer.lastActiveTime) : '—' }}
          </el-descriptions-item>
        </el-descriptions>

        <div class="detail-section-title">审核记录</div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="审核状态">
            <dict-tag :options="dd_leader_audit_status" :value="detail.auditStatus" />
          </el-descriptions-item>
          <el-descriptions-item label="审核人">{{ detail.auditByName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="审核时间">{{ detail.auditTime ? parseTime(detail.auditTime) : '—' }}</el-descriptions-item>
          <el-descriptions-item label="审核意见">{{ detail.auditRemark || '—' }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-section-title">关联团长与自提点</div>
        <template v-if="detail.auditStatus === 1 && (detail.approvedLeader || detail.approvedPickupPoint)">
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="团长姓名">{{ detail.approvedLeader?.leaderName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="团长登录账号">{{ detail.approvedLeader?.userName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="团长手机号">{{ detail.approvedLeader?.phone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="团长状态">
              <dict-tag
                v-if="detail.approvedLeader && detail.approvedLeader.status !== undefined"
                :options="dd_common_status"
                :value="detail.approvedLeader.status"
              />
              <span v-else>—</span>
            </el-descriptions-item>
          </el-descriptions>
          <el-descriptions :column="2" border size="small" class="point-desc">
            <el-descriptions-item label="自提点编码">{{ detail.approvedPickupPoint?.pointCode || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提点名称">{{ detail.approvedPickupPoint?.pointName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提点地址" :span="2">{{ detail.approvedPickupPoint?.fullAddress || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ detail.approvedPickupPoint?.contactName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ detail.approvedPickupPoint?.contactPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="营业时间">{{ detail.approvedPickupPoint?.businessHours || '—' }}</el-descriptions-item>
            <el-descriptions-item label="自提点状态">
              <dict-tag
                v-if="detail.approvedPickupPoint && detail.approvedPickupPoint.status !== undefined"
                :options="dd_common_status"
                :value="detail.approvedPickupPoint.status"
              />
              <span v-else>—</span>
            </el-descriptions-item>
          </el-descriptions>
        </template>
        <div v-else class="detail-empty">审核通过后在此展示关联的团长与自提点信息</div>
      </div>
      <template #footer>
        <el-button @click="detailOpen = false">关 闭</el-button>
      </template>
    </el-dialog>

    <!-- 审核通过配置 -->
    <el-dialog title="审核通过并配置团长与自提点" v-model="approveOpen" width="640px" append-to-body class="dd-leader-application-dialog">
      <div class="approve-summary">
        <div class="summary-row"><span class="summary-label">申请人</span><span>{{ approveRow.applicantName || '—' }}</span></div>
        <div class="summary-row"><span class="summary-label">联系电话</span><span>{{ approveRow.phone || '—' }}</span></div>
        <div class="summary-row"><span class="summary-label">拟经营自提点</span><span>{{ approveRow.pointName || '—' }}</span></div>
        <div class="summary-row"><span class="summary-label">自提点地址</span><span>{{ formatRegion(approveRow) }} {{ approveRow.address || '' }}</span></div>
      </div>
      <el-form :model="approveForm" label-width="100px" class="dialog-form">
        <el-form-item label="登录账号" required>
          <el-input v-model="approveForm.userName" placeholder="2-30位字母、数字、下划线或中划线" maxlength="30" />
        </el-form-item>
        <el-form-item label="初始密码" required>
          <el-input v-model="approveForm.password" type="password" show-password placeholder="6-20位初始密码" maxlength="20" />
        </el-form-item>
        <el-form-item label="自提点编码" required>
          <el-input v-model="approveForm.pointCode" placeholder="字母、数字、下划线或中划线，最长64位" maxlength="64" />
        </el-form-item>
        <el-form-item label="营业时间">
          <el-input v-model="approveForm.businessHours" placeholder="如 07:00-21:00" maxlength="128" />
        </el-form-item>
        <el-form-item label="联系人" required>
          <el-input v-model="approveForm.contactName" placeholder="请输入自提点联系人" maxlength="64" />
        </el-form-item>
        <el-form-item label="联系电话" required>
          <el-input v-model="approveForm.contactPhone" placeholder="请输入自提点联系电话" maxlength="11" />
        </el-form-item>
        <el-form-item label="审核意见">
          <el-input
            v-model="approveForm.auditRemark"
            type="textarea"
            :rows="2"
            placeholder="选填，最长255个字符"
            maxlength="255"
            show-word-limit
          />
        </el-form-item>
        <div class="tip">
          审核通过将同时创建团长后台账号（自动绑定「社区团长」角色）、团长档案与自提点；初始密码仅用于创建账号，系统不会保存或再次展示明文密码，请通过安全方式告知申请人。
        </div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="approveSubmitting" @click="submitApprove">确认通过</el-button>
          <el-button :disabled="approveSubmitting" @click="approveOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 审核拒绝 -->
    <el-dialog title="审核拒绝" v-model="rejectOpen" width="520px" append-to-body class="dd-leader-application-dialog">
      <div class="approve-summary">
        <div class="summary-row"><span class="summary-label">申请人</span><span>{{ rejectRow.applicantName || '—' }}</span></div>
        <div class="summary-row"><span class="summary-label">拟经营自提点</span><span>{{ rejectRow.pointName || '—' }}</span></div>
      </div>
      <el-form :model="rejectForm" label-width="90px" class="dialog-form">
        <el-form-item label="拒绝原因" required>
          <el-input
            v-model="rejectForm.auditRemark"
            type="textarea"
            :rows="3"
            placeholder="请填写拒绝原因，申请人将看到该原因并可重新申请"
            maxlength="255"
            show-word-limit
          />
        </el-form-item>
        <div class="tip">拒绝后不会创建团长账号及自提点，申请人可修改资料后重新提交申请，本次审核记录将保留。</div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="danger" :loading="rejectSubmitting" @click="submitReject">确认拒绝</el-button>
          <el-button :disabled="rejectSubmitting" @click="rejectOpen = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="DdLeaderApplication">
import { useRoute } from 'vue-router'
import { useRouteQuerySync, queryValue } from '@/utils/routeQuery'
import {
  listLeaderApplication,
  getLeaderApplication,
  approveLeaderApplication,
  rejectLeaderApplication
} from '@/api/dd/leaderApplication'
import type {
  LeaderApplicationListVo,
  LeaderApplicationDetailVo,
  LeaderApplicationQueryParams
} from '@/types/api/dd/leaderApplication'

const { proxy } = getCurrentInstance()
const route = useRoute()
const { dd_leader_audit_status, dd_common_status } = proxy.useDict('dd_leader_audit_status', 'dd_common_status')

const applicationList = ref<LeaderApplicationListVo[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(true)
const showSearch = ref<boolean>(true)
const dateRange = ref<string[]>([])

const detailOpen = ref<boolean>(false)
const detailLoading = ref<boolean>(false)
const detail = ref<LeaderApplicationDetailVo>({})

const approveOpen = ref<boolean>(false)
const approveSubmitting = ref<boolean>(false)
const approveRow = ref<LeaderApplicationListVo>({})
const approveForm = reactive({
  userName: '',
  password: '',
  pointCode: '',
  businessHours: '',
  contactName: '',
  contactPhone: '',
  auditRemark: ''
})

const rejectOpen = ref<boolean>(false)
const rejectSubmitting = ref<boolean>(false)
const rejectRow = ref<LeaderApplicationListVo>({})
const rejectForm = reactive({
  auditRemark: ''
})

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    applicantName: undefined,
    phone: undefined,
    pointName: undefined,
    auditStatus: undefined
  } as LeaderApplicationQueryParams
})
const { queryParams } = toRefs(data)

const phonePattern = /^1[3-9]\d{9}$/
const userNamePattern = /^[A-Za-z0-9_-]{2,30}$/
const pointCodePattern = /^[A-Za-z0-9_-]{1,64}$/

function formatRegion(row: { province?: string; city?: string; district?: string }) {
  const text = [row.province, row.city, row.district].filter(item => !!item).join(' / ')
  return text || '—'
}

function applyDateRange() {
  if (dateRange.value && dateRange.value.length === 2) {
    queryParams.value.beginTime = dateRange.value[0] + ' 00:00:00'
    queryParams.value.endTime = dateRange.value[1] + ' 23:59:59'
  } else {
    queryParams.value.beginTime = undefined
    queryParams.value.endTime = undefined
  }
}

function getList() {
  loading.value = true
  applyDateRange()
  listLeaderApplication(queryParams.value).then(response => {
    applicationList.value = response.rows || []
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

function handleDetail(row: LeaderApplicationListVo) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = {}
  getLeaderApplication(row.id as string).then(response => {
    detail.value = response.data || {}
    detailLoading.value = false
  }).catch(() => {
    detailLoading.value = false
  })
}

function openApprove(row: LeaderApplicationListVo) {
  approveRow.value = row
  approveForm.userName = ''
  approveForm.password = ''
  approveForm.pointCode = ''
  approveForm.businessHours = ''
  approveForm.contactName = row.applicantName || ''
  approveForm.contactPhone = row.phone || ''
  approveForm.auditRemark = ''
  approveOpen.value = true
}

function submitApprove() {
  if (approveSubmitting.value) return
  const userName = approveForm.userName.trim()
  const pointCode = approveForm.pointCode.trim()
  const contactName = approveForm.contactName.trim()
  const contactPhone = approveForm.contactPhone.trim()
  const businessHours = approveForm.businessHours.trim()
  const auditRemark = approveForm.auditRemark.trim()
  if (!userNamePattern.test(userName)) {
    proxy.$modal.msgWarning('登录账号需为2-30位字母、数字、下划线或中划线')
    return
  }
  if (!approveForm.password || approveForm.password.length < 6 || approveForm.password.length > 20) {
    proxy.$modal.msgWarning('初始密码长度需为6-20位')
    return
  }
  if (!pointCodePattern.test(pointCode)) {
    proxy.$modal.msgWarning('自提点编码只能为1-64位字母、数字、下划线或中划线')
    return
  }
  if (businessHours.length > 128) {
    proxy.$modal.msgWarning('营业时间长度不能超过128个字符')
    return
  }
  if (!contactName) {
    proxy.$modal.msgWarning('请输入自提点联系人')
    return
  }
  if (!phonePattern.test(contactPhone)) {
    proxy.$modal.msgWarning('请输入正确的联系电话')
    return
  }
  if (auditRemark.length > 255) {
    proxy.$modal.msgWarning('审核意见长度不能超过255个字符')
    return
  }
  proxy.$modal.confirm(
    '确认审核通过"' + (approveRow.value.applicantName || '') + '"的入驻申请？将同时创建团长后台账号、团长档案与自提点，操作不可撤销。'
  ).then(() => {
    approveSubmitting.value = true
    return approveLeaderApplication({
      id: approveRow.value.id,
      userName,
      password: approveForm.password,
      pointCode,
      businessHours: businessHours || undefined,
      contactName,
      contactPhone,
      auditRemark: auditRemark || undefined
    })
  }).then(() => {
    proxy.$modal.msgSuccess('审核通过，已创建团长账号与自提点')
    approveOpen.value = false
    getList()
  }).catch(() => {
    // 取消或请求异常
  }).finally(() => {
    approveSubmitting.value = false
  })
}

function openReject(row: LeaderApplicationListVo) {
  rejectRow.value = row
  rejectForm.auditRemark = ''
  rejectOpen.value = true
}

function submitReject() {
  if (rejectSubmitting.value) return
  const reason = rejectForm.auditRemark.trim()
  if (!reason) {
    proxy.$modal.msgWarning('请填写拒绝原因')
    return
  }
  if (reason.length > 255) {
    proxy.$modal.msgWarning('拒绝原因长度不能超过255个字符')
    return
  }
  proxy.$modal.confirm(
    '确认拒绝"' + (rejectRow.value.applicantName || '') + '"的入驻申请？拒绝后申请人可修改资料后重新申请。'
  ).then(() => {
    rejectSubmitting.value = true
    return rejectLeaderApplication({ id: rejectRow.value.id, auditRemark: reason })
  }).then(() => {
    proxy.$modal.msgSuccess('已拒绝该申请')
    rejectOpen.value = false
    getList()
  }).catch(() => {
    // 取消或请求异常
  }).finally(() => {
    rejectSubmitting.value = false
  })
}

// 支持工作台通过路由查询参数带入审核状态筛选（0待审核 1通过 2拒绝）；
// KeepAlive 缓存页面重复进入时同样应用筛选、重置分页并刷新数据
function applyRouteQuery(query: Record<string, any>) {
  const auditStatus = queryValue(query, 'auditStatus')
  if (!['0', '1', '2'].includes(auditStatus)) return false
  queryParams.value.auditStatus = auditStatus
  queryParams.value.pageNum = 1
  return true
}

applyRouteQuery(route.query as Record<string, any>)
useRouteQuerySync('/consumer/leaderApplication', applyRouteQuery, getList)

getList()
</script>

<style lang="scss">
.dd-leader-application-page,
.dd-leader-application-dialog {
  --el-color-primary: var(--el-color-success);
  --el-color-primary-light-3: #95d475;
  --el-color-primary-light-5: #b3e19d;
  --el-color-primary-light-7: #d1edc4;
  --el-color-primary-light-8: #e1f3d8;
  --el-color-primary-light-9: #f0f9eb;
  --el-color-primary-dark-2: #529b2e;
}

.dd-leader-application-dialog .detail-body {
  max-height: 68vh;
  overflow-y: auto;
  padding-right: 4px;
}

.dd-leader-application-dialog .detail-section-title {
  margin: 16px 0 8px;
  font-size: 14px;
  font-weight: 500;
  color: var(--el-text-color-primary);
  border-left: 3px solid var(--el-color-primary);
  padding-left: 8px;
  line-height: 1.2;
}

.dd-leader-application-dialog .detail-section-title:first-child {
  margin-top: 0;
}

.dd-leader-application-dialog .detail-empty {
  color: var(--el-text-color-placeholder);
  font-size: 13px;
  padding: 8px 0;
}

.dd-leader-application-dialog .point-desc {
  margin-top: 8px;
}

.dd-leader-application-dialog .approve-summary {
  background-color: var(--el-fill-color-light);
  border-radius: 4px;
  padding: 10px 12px;
  margin-bottom: 16px;
}

.dd-leader-application-dialog .summary-row {
  display: flex;
  font-size: 13px;
  line-height: 1.9;
  color: var(--el-text-color-regular);
}

.dd-leader-application-dialog .summary-label {
  flex-shrink: 0;
  width: 92px;
  color: var(--el-text-color-secondary);
}

.dd-leader-application-dialog .dialog-form .tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  line-height: 1.6;
  padding-left: 100px;
}
</style>
