import request from '@/utils/request'

// 查询AI报告列表
export function listReport(query) {
  return request({ url: '/fitness/report/list', method: 'get', params: query })
}

// AI分析生成报告（传入健身数据ID）
export function analyzeReport(fitnessDataId) {
  return request({ url: '/fitness/report/analyze/' + fitnessDataId, method: 'post' })
}

// 获取报告详情
export function getReport(id) {
  return request({ url: '/fitness/report/' + id, method: 'get' })
}

// 修改报告
export function updateReport(data) {
  return request({ url: '/fitness/report', method: 'put', data: data })
}

// 删除报告
export function delReport(id) {
  return request({ url: '/fitness/report/' + id, method: 'delete' })
}
