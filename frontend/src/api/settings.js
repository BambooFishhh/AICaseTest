import request from './request'

// 仅传递可编辑字段，防止旧版接口返回的敏感配置进入状态或被回传。
function editableSettings({ llmProvider, llmModel, llmBaseUrl }) {
  return { llmProvider, llmModel, llmBaseUrl }
}

export async function getSettings() {
  const res = await request.get('/settings')
  return res.data ? { ...res, data: editableSettings(res.data) } : res
}

export function updateSettings(data) {
  return request.put('/settings', editableSettings(data))
}

export function testLlm() {
  return request.post('/settings/test-llm')
}

// v3.17: 系统级默认生成参数
export function getDefaultGenerationParams() {
  return request.get('/settings/generation-params')
}

export function updateDefaultGenerationParams(data) {
  return request.put('/settings/generation-params', data)
}
