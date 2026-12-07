/**
 * Agent 服务 - 处理 SSE 连接
 */
export class AgentService {
  
  constructor() {
    this.controller = null
    this.currentRunId = null
  }
  
  /**
   * 发送消息并接收流式响应
   */
  async sendMessage(conversationId, message, callbacks) {
    const { onToken, onEvent, onComplete, onError } = callbacks
    
    // 取消之前的请求
    this.stopGeneration()
    
    this.controller = new AbortController()
    
    try {
      const response = await fetch('/api/agent/chat/stream', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({
          conversationId,
          message
        }),
        signal: this.controller.signal
      })
      
      if (!response.ok) {
        throw new Error(`HTTP ${response.status}: ${response.statusText}`)
      }
      
      // 解析 SSE 流
      await this.parseSSEStream(response.body, onToken, onEvent, onComplete, onError)
      
    } catch (error) {
      if (error.name === 'AbortError') {
        console.log('Request cancelled by user')
      } else {
        onError(error)
      }
    }
  }
  
  /**
   * 停止生成
   */
  stopGeneration() {
    if (this.controller) {
      this.controller.abort()
      this.controller = null
    }
    
    // 通知后端取消
    if (this.currentRunId) {
      fetch(`/api/agent/runs/${this.currentRunId}/cancel`, {
        method: 'POST'
      }).catch(err => console.error('Error cancelling run:', err))
      
      this.currentRunId = null
    }
  }
  
  /**
   * 解析 SSE 流
   */
  async parseSSEStream(body, onToken, onEvent, onComplete, onError) {
    
    const reader = body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''
    
    try {
      while (true) {
        const { done, value } = await reader.read()
        
        if (done) {
          break
        }
        
        buffer += decoder.decode(value, { stream: true })
        
        // 按行分割
        const lines = buffer.split('\n')
        buffer = lines.pop() || '' // 保留不完整的行
        
        let eventId = null
        let eventType = null
        let eventData = null
        
        for (const line of lines) {
          
          if (line.startsWith('id:')) {
            eventId = parseInt(line.substring(3).trim())
          } else if (line.startsWith('event:')) {
            eventType = line.substring(6).trim()
          } else if (line.startsWith('data:')) {
            eventData = line.substring(5).trim()
          } else if (line.startsWith(':')) {
            // 注释（心跳），忽略
            continue
          } else if (line === '') {
            // 空行表示事件结束
            if (eventType && eventData) {
              this.handleEvent(eventId, eventType, eventData, onToken, onEvent)
            }
            eventId = null
            eventType = null
            eventData = null
          }
        }
      }
      
      onComplete()
      
    } catch (error) {
      onError(error)
    } finally {
      reader.releaseLock()
    }
  }
  
  /**
   * 处理单个事件
   */
  handleEvent(eventId, eventType, eventData, onToken, onEvent) {
    
    try {
      const payload = JSON.parse(eventData)
      
      const event = {
        eventId: eventId || 0,
        eventType,
        payload
      }
      
      // 保存 runId
      if (eventType === 'completed' && payload.runId) {
        this.currentRunId = payload.runId
      }
      
      // 特殊处理 token 事件
      if (eventType === 'token') {
        onToken(payload.content || payload)
      }
      
      // 通知所有事件
      onEvent(event)
      
    } catch (error) {
      console.error('Error parsing event data:', error)
    }
  }
}
