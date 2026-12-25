import { get, post } from '@/utils/request'

// 我的团长入驻申请（当前是否可申请 + 历次申请记录）
export const getMyLeaderApplications = () => get('/api/leader-application/mine')

// 我的申请详情（服务端校验归属）
export const getMyLeaderApplicationDetail = (id) => get('/api/leader-application/mine/' + id)

// 提交团长入驻申请（默认待审核）
export const submitLeaderApplication = (data) => post('/api/leader-application/submit', data)
