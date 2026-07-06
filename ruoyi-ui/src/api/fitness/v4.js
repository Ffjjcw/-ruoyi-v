import request from '@/utils/request'

// 提交训练反馈
export function submitFeedback(data) { return request({ url:'/fitness/adaptive/feedback', method:'post', data }) }
// 获取自适应调整
export function getAdaptiveAdjust() { return request({ url:'/fitness/adaptive/adjust', method:'get' }) }

// 伤病档案
export function getInjuryList() { return request({ url:'/fitness/injury/list', method:'get' }) }
export function saveInjury(data) { return request({ url:'/fitness/injury', method:'post', data }) }
export function getInjuryRules(injuryType) { return request({ url:'/fitness/injury/rules?injuryType='+injuryType, method:'get' }) }
export function generateSafePlan() { return request({ url:'/fitness/injury/generate-plan', method:'post' }) }

// 饮食
export function saveIntake(data) { return request({ url:'/fitness/nutrition/intake', method:'post', data }) }
export function getNutritionSummary(date) { return request({ url:'/fitness/nutrition/summary?date='+date, method:'get' }) }
export function getNutritionWeekly() { return request({ url:'/fitness/nutrition/weekly', method:'get' }) }
export function getNutritionAdjust() { return request({ url:'/fitness/nutrition/adjust', method:'get' }) }

// 预警
export function getRiskAlerts() { return request({ url:'/fitness/risk/alerts', method:'get' }) }
export function readAlert(id) { return request({ url:'/fitness/risk/alerts/'+id+'/read', method:'put' }) }
