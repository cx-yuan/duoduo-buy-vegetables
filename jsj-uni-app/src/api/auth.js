import { post } from '@/utils/request'

export const sendCode = (phone) => post('/api/auth/send-code', { phone })

export const phoneLogin = (phone, code) => post('/api/auth/phone-login', { phone, code })

export const getCurrentUser = () => post('/api/auth/current-user')

// 退出登录：跳过全局 401 处理，避免 Token 已失效时重复提示与循环跳转
export const logout = () => post('/api/auth/logout', {}, { skipAuthHandler: true })
