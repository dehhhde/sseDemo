<template>
  <div class="chat-container">
    <!-- 头部 -->
    <div class="chat-header">
      <h1>🤖 SSE Agent Demo</h1>
      <div class="status-indicator">
        <span class="status-dot" :class="{ generating: isGenerating }"></span>
        <span>{{ isGenerating ? '生成中...' : '就绪' }}</span>
      </div>
    </div>
    
    <!-- 消息区域 -->
    <div class="messages-container" ref="messagesContainer">
      <div v-for="msg in messages" :key="msg.id" :class="['message', msg.role]">
        <div class="message-bubble">
          {{ msg.content }}
        </div>
      </div>
      
      <!-- 工具调用显示 -->
      <div v-if="toolCalls.length > 0" class="tool-calls">
        <div>🔧 工具调用：</div>
        <div v-for="tool in toolCalls" :key="tool.id" :class="['tool-call', tool.status]">
          <span>{{ tool.name }}</span>
          <span v-if="tool.status === 'running'">⏳ 执行中...</span>
          <span v-else-if="tool.status === 'completed'">✅ 完成</span>
          <span v-else-if="tool.status === 'failed'">❌ 失败</span>
        </div>
      </div>
    </div>
    
    <!-- 输入区域 -->
    <div class="input-area">
      <textarea 
        v-model="inputMessage" 
        @keydown.enter.prevent="sendMessage"
        :disabled="isGenerating"
        placeholder="输入消息... (Ctrl+Enter 发送)"
        rows="3"
      />
      <button 
        v-if="!isGenerating" 
        @click="sendMessage"
        :disabled="!inputMessage.trim()"
        class="send-button"
      >
        发送
      </button>
      <button 
        v-else 
        @click="stopGeneration"
        class="stop-button"
      >
        停止
      </button>
    </div>
    
    <!-- 指标显示 -->
    <div class="metrics">
      <span>总消息数: {{ messages.length }}</span>
      <span>事件数: {{ eventCount }}</span>
      <span>会话ID: {{ conversationId }}</span>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue'
import { AgentService } from './agentService.js'

const agentService = new AgentService()

// 状态
const messages = ref([])
const inputMessage = ref('')
const isGenerating = ref(false)
const currentAssistantMessage = ref('')
const toolCalls = ref([])
const eventCount = ref(0)
const conversationId = ref('demo_conv_' + Date.now())
const messagesContainer = ref(null)

// 添加欢迎消息
onMounted(() => {
  messages.value.push({
    id: Date.now(),
    role: 'assistant',
    content: '你好！我是 SSE Agent Demo。我可以模拟流式生成和工具调用。请输入消息开始对话。'
  })
})

/**
 * 发送消息
 */
function sendMessage() {
  if (!inputMessage.value.trim() || isGenerating.value) return
  
  // 添加用户消息
  messages.value.push({
    id: Date.now(),
    role: 'user',
    content: inputMessage.value
  })
  
  const userInput = inputMessage.value
  inputMessage.value = ''
  isGenerating.value = true
  currentAssistantMessage.value = ''
  toolCalls.value = []
  
  // 添加助手消息占位
  const assistantMsgId = Date.now() + 1
  messages.value.push({
    id: assistantMsgId,
    role: 'assistant',
    content: ''
  })
  
  scrollToBottom()
  
  // 发送请求
  agentService.sendMessage(
    conversationId.value,
    userInput,
    {
      // onToken: 接收 token
      onToken: (token) => {
        currentAssistantMessage.value += token
        const msg = messages.value.find(m => m.id === assistantMsgId)
        if (msg) {
          msg.content = currentAssistantMessage.value
        }
        scrollToBottom()
      },
      
      // onEvent: 处理事件
      onEvent: (event) => {
        eventCount.value++
        
        if (event.eventType === 'tool_start') {
          toolCalls.value.push({
            id: event.payload.toolCallId,
            name: event.payload.toolName,
            status: 'running'
          })
        } else if (event.eventType === 'tool_result') {
          const tool = toolCalls.value.find(t => t.id === event.payload.toolCallId)
          if (tool) {
            tool.status = event.payload.success ? 'completed' : 'failed'
          }
        } else if (event.eventType === 'error') {
          console.error('Agent error:', event.payload)
          alert('错误: ' + (event.payload.message || '未知错误'))
        } else if (event.eventType === 'completed') {
          console.log('Generation completed:', event.payload)
        }
      },
      
      // onComplete: 完成
      onComplete: () => {
        isGenerating.value = false
        toolCalls.value = []
        console.log('Stream completed')
      },
      
      // onError: 错误
      onError: (error) => {
        isGenerating.value = false
        console.error('Stream error:', error)
        alert('生成失败: ' + error.message)
      }
    }
  )
}

/**
 * 停止生成
 */
function stopGeneration() {
  agentService.stopGeneration()
  isGenerating.value = false
  toolCalls.value = []
}

/**
 * 滚动到底部
 */
function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}
</script>
