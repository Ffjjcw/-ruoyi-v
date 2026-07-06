import request from '@/utils/request'

// 动作列表
export function listExercises(params) { return request({ url:'/fitness/exercise/list', method:'get', params }) }

// 动作详情
export function getExercise(id) { return request({ url:'/fitness/exercise/'+id, method:'get' }) }
