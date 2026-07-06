import request from '@/utils/request'

// 计划列表
export function listPlans() { return request({ url:'/fitness/split/list', method:'get' }) }

// 获取激活计划
export function getActivePlan() { return request({ url:'/fitness/split/active', method:'get' }) }

// 获取预设模板
export function getTemplates() { return request({ url:'/fitness/split/templates', method:'get' }) }

// 创建/更新
export function savePlan(data) { return request({ url:'/fitness/split', method:'post', data }) }

// 激活
export function activatePlan(id) { return request({ url:'/fitness/split/'+id+'/activate', method:'put' }) }

// 删除
export function delPlan(id) { return request({ url:'/fitness/split/'+id, method:'delete' }) }
