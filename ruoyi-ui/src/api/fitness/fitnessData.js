import request from '@/utils/request'

// 查询健身数据列表
export function listFitnessData(query) {
  return request({ url: '/fitness/data/list', method: 'get', params: query })
}

// 查询健身数据详细
export function getFitnessData(id) {
  return request({ url: '/fitness/data/' + id, method: 'get' })
}

// 新增健身数据
export function addFitnessData(data) {
  return request({ url: '/fitness/data', method: 'post', data: data })
}

// 修改健身数据
export function updateFitnessData(data) {
  return request({ url: '/fitness/data', method: 'put', data: data })
}

// 删除健身数据
export function delFitnessData(id) {
  return request({ url: '/fitness/data/' + id, method: 'delete' })
}
