import request from '@/utils/request'

// 获取学员列表
export function getStudentList(query) {
  return request({ url: '/fitness/coach/students', method: 'get', params: query })
}

// 查看学员健身数据
export function getStudentData(userId, query) {
  return request({ url: '/fitness/coach/student/' + userId + '/data', method: 'get', params: query })
}

// 查看学员AI报告
export function getStudentReports(userId, query) {
  return request({ url: '/fitness/coach/student/' + userId + '/reports', method: 'get', params: query })
}

// 查看学员推荐方案
export function getStudentRecommendations(userId, query) {
  return request({ url: '/fitness/coach/student/' + userId + '/recommendations', method: 'get', params: query })
}

// 教练审核报告
export function reviewReport(reportId, data) {
  return request({ url: '/fitness/coach/report/' + reportId + '/review', method: 'put', data: data })
}

// 教练审核推荐方案
export function reviewRecommendation(recId, data) {
  return request({ url: '/fitness/coach/recommendation/' + recId + '/review', method: 'put', data: data })
}
