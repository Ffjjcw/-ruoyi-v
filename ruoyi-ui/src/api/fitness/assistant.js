import request from '@/utils/request'

// 智能助手对话
export function chatAssistant(messages, systemPrompt) {
  return request({ url: '/fitness/assistant/chat', method: 'post', data: { messages, systemPrompt } })
}

// 获取快捷提问
export function getQuickQuestions() {
  return request({ url: '/fitness/assistant/quick-questions', method: 'get' })
}
