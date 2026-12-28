<template>
   <div class="app-container">
      <el-row :gutter="20">
         <el-col :span="6" :xs="24">
            <el-card class="box-card">
               <template v-slot:header>
                 <div class="clearfix">
                   <span>{{ state.leaderAccount ? '团长个人信息' : '个人信息' }}</span>
                 </div>
               </template>
               <div>
                  <div class="text-center">
                     <userAvatar />
                  </div>
                  <ul class="list-group list-group-striped">
                     <template v-if="state.leaderAccount">
                        <li class="list-group-item">
                           <svg-icon icon-class="user" />登录账号
                           <div class="pull-right">{{ state.leaderProfile?.userName || state.user.userName }}</div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="user" />团长姓名
                           <div class="pull-right">{{ state.leaderProfile?.leaderName || '—' }}</div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="phone" />联系电话
                           <div class="pull-right">{{ state.leaderProfile?.phone || '—' }}</div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="tree" />所属自提点
                           <div class="pull-right leader-points">
                              <template v-if="leaderPickupPoints.length > 0">
                                 <div v-for="point in leaderPickupPoints" :key="String(point.id)">
                                    {{ point.pointName || '未命名自提点' }}
                                 </div>
                              </template>
                              <span v-else>—</span>
                           </div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="peoples" />账号状态
                           <div class="pull-right">
                              <el-tag :type="state.user.status === '0' ? 'success' : 'danger'" size="small">{{ state.user.status === '0' ? '正常' : '停用' }}</el-tag>
                           </div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="peoples" />所属角色
                           <div class="pull-right">{{ state.roleGroup || '社区团长' }}</div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="date" />创建日期
                           <div class="pull-right">{{ state.user.createTime }}</div>
                        </li>
                     </template>
                     <template v-else>
                        <li class="list-group-item">
                           <svg-icon icon-class="user" />用户名称
                           <div class="pull-right">{{ state.user.userName }}</div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="phone" />手机号码
                           <div class="pull-right">{{ state.user.phonenumber }}</div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="email" />用户邮箱
                           <div class="pull-right">{{ state.user.email }}</div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="tree" />所属部门
                           <div class="pull-right" v-if="state.user.dept">{{ state.user.dept.deptName }} / {{ state.postGroup }}</div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="peoples" />所属角色
                           <div class="pull-right">{{ state.roleGroup }}</div>
                        </li>
                        <li class="list-group-item">
                           <svg-icon icon-class="date" />创建日期
                           <div class="pull-right">{{ state.user.createTime }}</div>
                        </li>
                     </template>
                  </ul>
               </div>
            </el-card>
         </el-col>
         <el-col :span="18" :xs="24">
            <el-card>
               <template v-slot:header>
                 <div class="clearfix">
                   <span>{{ state.leaderAccount ? '团长资料与安全' : '基本资料' }}</span>
                 </div>
               </template>
               <el-tabs v-model="selectedTab">
                  <el-tab-pane label="基本资料" name="userinfo">
                     <leaderInfo
                        v-if="state.leaderAccount"
                        :user="state.user"
                        :leader-profile="state.leaderProfile"
                        :role-group="state.roleGroup"
                     />
                     <userInfo v-else :user="state.user" />
                  </el-tab-pane>
                  <el-tab-pane label="修改密码" name="resetPwd">
                     <resetPwd />
                  </el-tab-pane>
               </el-tabs>
            </el-card>
         </el-col>
      </el-row>
   </div>
</template>

<script setup lang="ts" name="Profile">
import userAvatar from "./userAvatar.vue"
import userInfo from "./userInfo.vue"
import leaderInfo from "./leaderInfo.vue"
import resetPwd from "./resetPwd.vue"
import { getUserProfile } from "@/api/system/user"
import type { SysUser, LeaderProfileInfo } from '@/types/api/system/user'

const route = useRoute()
const selectedTab = ref<string>("userinfo")

interface UserProfileState {
  user: SysUser
  roleGroup: string
  postGroup: string
  leaderAccount: boolean
  leaderProfile?: LeaderProfileInfo
}

const state = reactive<UserProfileState>({
  user: {} as SysUser,
  roleGroup: '',
  postGroup: '',
  leaderAccount: false,
  leaderProfile: undefined
})

const leaderPickupPoints = computed(() => (state.leaderProfile && state.leaderProfile.pickupPoints) || [])

function getUser() {
  getUserProfile().then(response => {
    state.user = response.data || ({} as SysUser)
    state.roleGroup = response.roleGroup || ''
    state.postGroup = response.postGroup || ''
    state.leaderAccount = response.leaderAccount === true
    state.leaderProfile = response.leaderProfile
  })
}

onMounted(() => {
  const activeTab = route.params && route.params.activeTab
  if (activeTab) {
    selectedTab.value = activeTab as string
  }
  getUser()
})
</script>

<style scoped>
.leader-points {
  max-width: 150px;
  text-align: right;
  line-height: 1.5;
}
</style>
