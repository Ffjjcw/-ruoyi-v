import request from '@/utils/request'

// 查询推荐方案列表
export function listRecommendation(query) {
  return request({ url: '/fitness/recommendation/list', method: 'get', params: query })
}

// AI生成推荐方案（传入报告ID）
export function generateRecommendation(reportId) {
  return request({ url: '/fitness/recommendation/generate/' + reportId, method: 'post' })
}

// 获取推荐方案详情
export function getRecommendation(id) {
  return request({ url: '/fitness/recommendation/' + id, method: 'get' })
}

// 修改推荐方案
export function updateRecommendation(data) {
  return request({ url: '/fitness/recommendation', method: 'put', data: data })
}

// 删除推荐方案
export function delRecommendation(id) {
  return request({ url: '/fitness/recommendation/' + id, method: 'delete' })
}
