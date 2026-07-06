import request from '@/utils/request'

// 仪表盘总览
export function getBoardSummary() { return request({ url:'/fitness/board/summary', method:'get' }) }
// 图表数据
export function getBoardCharts() { return request({ url:'/fitness/board/charts', method:'get' }) }
// 积分记录
export function getPoints(params) { return request({ url:'/fitness/board/points', method:'get', params }) }
// 积分排名
export function getRankings() { return request({ url:'/fitness/board/rankings', method:'get' }) }
// 月度报告
export function getMonthlyReport(month) { return request({ url:'/fitness/board/monthly-report?month='+month, method:'get' }) }
