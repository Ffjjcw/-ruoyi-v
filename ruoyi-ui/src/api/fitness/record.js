import request from '@/utils/request'

// 训练记录列表
export function listRecords(params) { return request({ url:'/fitness/record/list', method:'get', params }) }

// 新增一组训练记录
export function addRecord(data) { return request({ url:'/fitness/record', method:'post', data }) }

// 批量新增
export function batchAddRecord(data) { return request({ url:'/fitness/record/batch', method:'post', data }) }

// 负荷曲线
export function getLoadCurve(exerciseName) { return request({ url:'/fitness/record/load-curve?exerciseName='+exerciseName, method:'get' }) }

// 肌群汇总
export function getMuscleSummary(days) { return request({ url:'/fitness/record/muscle-summary?days='+(days||30), method:'get' }) }

// 热力图
export function getHeatmap(days) { return request({ url:'/fitness/record/heatmap?days='+(days||90), method:'get' }) }

// 删除
export function delRecord(id) { return request({ url:'/fitness/record/'+id, method:'delete' }) }
