import request from '@/utils/request'

// 获取当前用户健身角色
export function getCurrentRole() {
  return request({ url: '/fitness/role/current', method: 'get' })
}

// 获取完整角色信息
export function getRoleInfo() {
  return request({ url: '/fitness/role/info', method: 'get' })
}

// 选择/设置健身角色
export function selectRole(fitnessRole) {
  return request({ url: '/fitness/role/select', method: 'post', data: { fitnessRole } })
}
