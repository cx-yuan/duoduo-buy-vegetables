<template>
  <view class="profile-edit-page">
    <!-- 未登录提示 -->
    <view class="state-card" v-if="!userStore.isLoggedIn">
      <text class="state-title">请先登录</text>
      <text class="state-text">登录后可编辑头像、昵称与个人简介</text>
      <view class="state-btn" @click="goLogin">去登录</view>
    </view>

    <!-- 加载中 -->
    <view class="state-card" v-else-if="loading && !loaded">
      <text class="state-text">加载中...</text>
    </view>

    <!-- 加载失败 -->
    <view class="state-card" v-else-if="loadError && !loaded">
      <text class="state-text">资料加载失败，请稍后重试</text>
      <view class="state-btn" @click="loadProfile(true)">重新加载</view>
    </view>

    <template v-else>
      <!-- 头像 -->
      <view class="form-card avatar-card">
        <text class="card-title">头像</text>
        <view class="avatar-row">
          <view class="avatar-wrap">
            <image
              v-if="avatarUrl && !avatarError"
              class="avatar-img"
              :src="avatarUrl"
              mode="aspectFill"
              @error="onAvatarError"
            />
            <view v-else class="avatar-placeholder">
              <text class="avatar-placeholder-text">{{ avatarText }}</text>
            </view>
          </view>
          <view class="avatar-action">
            <view class="upload-btn" :class="{ disabled: uploading || saving }" @click="chooseAvatar">
              {{ uploading ? '上传中...' : '更换头像' }}
            </view>
            <text class="avatar-tip">支持 jpg / png / gif / bmp，大小不超过 2MB</text>
          </view>
        </view>
      </view>

      <!-- 基本资料 -->
      <view class="form-card">
        <text class="card-title">基本资料</text>

        <view class="field">
          <view class="field-head">
            <text class="field-label">昵称</text>
            <text class="field-count">{{ nicknameLength }}/30</text>
          </view>
          <input
            v-model="form.nickname"
            maxlength="30"
            placeholder="请输入昵称"
            placeholder-class="field-placeholder"
            class="field-input"
            :disabled="saving"
          />
        </view>

        <view class="field">
          <view class="field-head">
            <text class="field-label">个人简介</text>
            <text class="field-count">{{ bioLength }}/100</text>
          </view>
          <textarea
            v-model="form.bio"
            maxlength="100"
            placeholder="介绍一下自己吧（选填）"
            placeholder-class="field-placeholder"
            class="field-textarea"
            auto-height
            :disabled="saving"
          />
        </view>

        <view class="phone-row">
          <text class="phone-label">登录手机号</text>
          <text class="phone-value">{{ maskedPhone }}</text>
        </view>
        <text class="phone-tip">手机号仅支持脱敏展示，暂不支持换绑</text>
      </view>

      <view class="save-btn" :class="{ disabled: saving || uploading }" @click="handleSave">
        {{ saving ? '保存中...' : '保存资料' }}
      </view>
    </template>

    <view class="safe-bottom"></view>
  </view>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/modules/user'
import { updateProfile, uploadAvatar } from '@/api/user'
import { resolveResourceUrl } from '@/utils/mall'

const userStore = useUserStore()

const form = reactive({
  nickname: '',
  bio: ''
})
const loaded = ref(false)
const loading = ref(false)
const loadError = ref(false)
const saving = ref(false)
const uploading = ref(false)
const avatarPath = ref('')
const avatarError = ref(false)
const maskedPhone = ref('未绑定手机号')
let loadSeq = 0

const avatarUrl = computed(() => resolveResourceUrl(avatarPath.value || ''))
const avatarText = computed(() => (form.nickname || '用').trim().slice(0, 1) || '用')
const nicknameLength = computed(() => (form.nickname || '').length)
const bioLength = computed(() => (form.bio || '').length)

const onAvatarError = () => {
  avatarError.value = true
}

const applyProfile = (data) => {
  if (!data) return
  // 禁止将其他账号的资料应用到当前页面
  const currentId = userStore.currentUserId
  if (currentId && data.userId !== undefined && data.userId !== null && data.userId !== ''
    && String(data.userId) !== currentId) {
    return
  }
  avatarPath.value = data.avatar || ''
  avatarError.value = false
  maskedPhone.value = data.maskedPhone || '未绑定手机号'
  if (!loaded.value) {
    form.nickname = data.nickname || ''
    form.bio = data.bio || ''
    loaded.value = true
  }
}

const resetPageState = () => {
  loadSeq++
  loaded.value = false
  loading.value = false
  loadError.value = false
  saving.value = false
  uploading.value = false
  form.nickname = ''
  form.bio = ''
  avatarPath.value = ''
  avatarError.value = false
  maskedPhone.value = '未绑定手机号'
}

const loadProfile = async (showLoading = false) => {
  if (!userStore.isLoggedIn) {
    resetPageState()
    return
  }
  const seq = ++loadSeq
  const identity = userStore.captureIdentity()
  if (showLoading || !loaded.value) {
    loading.value = true
  }
  loadError.value = false
  try {
    const res = await userStore.refreshProfile()
    if (seq !== loadSeq || !userStore.isIdentityCurrent(identity, res && res.userId)) return
    if (res) {
      applyProfile(res)
    } else if (!loaded.value) {
      applyProfile(userStore.userInfo)
    }
  } catch (e) {
    if (e && e.stale) return
    if (seq === loadSeq && userStore.isIdentityCurrent(identity) && !loaded.value) {
      loadError.value = true
    }
  } finally {
    if (seq === loadSeq) {
      loading.value = false
    }
  }
}

const chooseAvatar = () => {
  if (uploading.value || saving.value) return
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: (res) => {
      const temp = res && res.tempFiles && res.tempFiles[0]
      const filePath = (temp && temp.path) || (res && res.tempFilePaths && res.tempFilePaths[0])
      if (!filePath) return
      const size = temp && temp.size ? Number(temp.size) : 0
      if (size > 2 * 1024 * 1024) {
        uni.showToast({ title: '头像图片大小不能超过2MB', icon: 'none' })
        return
      }
      doUploadAvatar(filePath)
    }
  })
}

const doUploadAvatar = async (filePath) => {
  if (uploading.value) return
  const identity = userStore.captureIdentity()
  uploading.value = true
  try {
    const res = await uploadAvatar(filePath)
    // 响应返回时校验当前 Token / 用户ID 是否仍与发起时一致，旧账号结果不得覆盖新账号
    if (!userStore.isIdentityCurrent(identity, res && res.userId)) return
    if (res) {
      avatarPath.value = res.avatar || ''
      avatarError.value = false
      maskedPhone.value = res.maskedPhone || maskedPhone.value
      userStore.setProfile(res)
      uni.showToast({ title: '头像已更新', icon: 'none' })
    }
  } catch (e) {
    if (e && e.stale) return
    // 失败提示已由 api/user.js 统一处理；账号已变化时静默忽略
  } finally {
    uploading.value = false
  }
}

const handleSave = async () => {
  if (saving.value || uploading.value) return
  const nickname = (form.nickname || '').trim()
  const bio = (form.bio || '').trim()
  if (!nickname) {
    uni.showToast({ title: '请输入昵称', icon: 'none' })
    return
  }
  if (nickname.length > 30) {
    uni.showToast({ title: '昵称长度不能超过30个字符', icon: 'none' })
    return
  }
  if (bio.length > 100) {
    uni.showToast({ title: '个人简介长度不能超过100个字符', icon: 'none' })
    return
  }
  const identity = userStore.captureIdentity()
  saving.value = true
  try {
    const res = await updateProfile({ nickname, bio })
    // 旧账号的保存成功响应不得覆盖新账号资料、不得触发新账号页面跳转
    if (!userStore.isIdentityCurrent(identity, res && res.userId)) return
    if (res) {
      userStore.setProfile(res)
      form.nickname = res.nickname || nickname
      form.bio = res.bio || ''
      avatarPath.value = res.avatar || avatarPath.value
      maskedPhone.value = res.maskedPhone || maskedPhone.value
    }
    uni.showToast({ title: '资料已保存', icon: 'none' })
    setTimeout(() => {
      if (userStore.isIdentityCurrent(identity)) {
        goBack()
      }
    }, 400)
  } catch (e) {
    if (e && e.stale) return
    // 业务错误与网络异常已由 request.js 统一提示；账号已变化时静默忽略
  } finally {
    saving.value = false
  }
}

const goBack = () => {
  const pages = typeof getCurrentPages === 'function' ? getCurrentPages() : []
  if (pages && pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.redirectTo({ url: '/pages/profile/index' })
  }
}

const goLogin = () => {
  uni.navigateTo({ url: '/pages/login/index' })
}

onShow(() => {
  loadProfile(!loaded.value)
})

// 切换账号或退出登录时清除页面内旧用户资料，避免短暂展示其他账号信息
watch(() => userStore.token, () => {
  resetPageState()
  if (userStore.isLoggedIn) {
    loadProfile(true)
  }
})
</script>

<style scoped>
.profile-edit-page {
  min-height: 100vh;
  background-color: #f5f7f5;
  padding: 24rpx 24rpx 0;
  box-sizing: border-box;
}

.state-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 20rpx;
  padding: 96rpx 32rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.state-title {
  font-size: 32rpx;
  font-weight: 600;
  color: #1f2d24;
  margin-bottom: 12rpx;
}

.state-text {
  font-size: 26rpx;
  color: #84938a;
  line-height: 1.6;
  text-align: center;
}

.state-btn {
  margin-top: 28rpx;
  padding: 14rpx 48rpx;
  font-size: 26rpx;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 36rpx;
}

.form-card {
  background-color: #ffffff;
  border: 1rpx solid #e6efe8;
  border-radius: 20rpx;
  padding: 28rpx 24rpx;
  margin-bottom: 20rpx;
}

.card-title {
  display: block;
  font-size: 30rpx;
  font-weight: 700;
  color: #1f2d24;
  padding-left: 14rpx;
  border-left: 6rpx solid #22a05a;
  line-height: 1.2;
  margin-bottom: 24rpx;
}

.avatar-row {
  display: flex;
  align-items: center;
}

.avatar-wrap {
  width: 140rpx;
  height: 140rpx;
  border-radius: 50%;
  overflow: hidden;
  background-color: #e6f5ec;
  flex-shrink: 0;
}

.avatar-img {
  width: 140rpx;
  height: 140rpx;
  display: block;
}

.avatar-placeholder {
  width: 140rpx;
  height: 140rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-placeholder-text {
  font-size: 56rpx;
  font-weight: 700;
  color: #1f8a4c;
}

.avatar-action {
  flex: 1;
  min-width: 0;
  margin-left: 24rpx;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.upload-btn {
  padding: 14rpx 36rpx;
  font-size: 26rpx;
  font-weight: 600;
  color: #1f8a4c;
  background-color: #e6f5ec;
  border-radius: 32rpx;
}

.upload-btn.disabled {
  color: #9aa8a0;
  background-color: #f1f6f2;
}

.avatar-tip {
  margin-top: 14rpx;
  font-size: 22rpx;
  color: #9aa8a0;
  line-height: 1.5;
}

.field {
  margin-bottom: 28rpx;
}

.field-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.field-label {
  font-size: 26rpx;
  font-weight: 600;
  color: #2f3d34;
}

.field-count {
  font-size: 22rpx;
  color: #9aa8a0;
}

.field-input {
  height: 88rpx;
  padding: 0 24rpx;
  font-size: 30rpx;
  color: #1f2d24;
  background-color: #f7faf8;
  border: 1rpx solid #e6efe8;
  border-radius: 14rpx;
  box-sizing: border-box;
}

.field-textarea {
  width: 100%;
  min-height: 160rpx;
  padding: 20rpx 24rpx;
  font-size: 28rpx;
  color: #1f2d24;
  background-color: #f7faf8;
  border: 1rpx solid #e6efe8;
  border-radius: 14rpx;
  box-sizing: border-box;
  line-height: 1.6;
}

.field-placeholder {
  color: #a5b2aa;
  font-size: 28rpx;
}

.phone-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 24rpx;
  background-color: #f7faf8;
  border-radius: 14rpx;
}

.phone-label {
  font-size: 26rpx;
  color: #5c6b62;
}

.phone-value {
  font-size: 28rpx;
  color: #1f2d24;
  font-weight: 600;
}

.phone-tip {
  display: block;
  margin-top: 12rpx;
  font-size: 22rpx;
  color: #9aa8a0;
}

.save-btn {
  margin-top: 12rpx;
  height: 88rpx;
  line-height: 88rpx;
  text-align: center;
  font-size: 32rpx;
  font-weight: 600;
  color: #ffffff;
  background-color: #22a05a;
  border-radius: 44rpx;
}

.save-btn.disabled {
  background-color: #b8cfc0;
}

.safe-bottom {
  height: calc(40rpx + env(safe-area-inset-bottom));
}
</style>
