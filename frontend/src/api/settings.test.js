import { describe, expect, it, vi } from 'vitest'
import request from './request'
import { getSettings, updateSettings } from './settings'

vi.mock('./request', () => ({
  default: { get: vi.fn(), put: vi.fn() }
}))

const editable = {
  llmProvider: 'mimo',
  llmModel: 'mimo-v2.5',
  llmBaseUrl: 'https://example.org/v1'
}
const legacy = { ...editable, llmApiKey: '***' }

describe('LLM 设置', () => {
  it('从旧版响应中移除密钥字段，保留其余配置', async () => {
    request.get.mockResolvedValueOnce({ code: 200, data: legacy })
    expect(await getSettings()).toEqual({ code: 200, data: editable })
    expect(request.get).toHaveBeenCalledWith('/settings')
  })

  it('只提交服务商、模型和服务地址', async () => {
    await updateSettings(legacy)
    expect(request.put).toHaveBeenCalledWith('/settings', editable)
  })
})
