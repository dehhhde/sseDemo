package com.example.sse.service;

import com.example.sse.manager.cancellation.CancellationToken;
import com.example.sse.model.AgentEvent;
import com.example.sse.model.AgentRunContext;
import com.example.sse.model.RunStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

/**
 * Agent 服务 - 模拟 Agent 执行
 */
@Slf4j
@Service
public class AgentService {
    
    /**
     * 执行 Agent（模拟流式生成）
     */
    public void executeAgent(AgentRunContext context, String userMessage) {
        
        try {
            log.info("Starting agent execution: runId={}, message={}", 
                    context.getRunId(), userMessage);
            
            context.setStatus(RunStatus.RUNNING);
            
            CancellationToken token = context.getCancellationTokenSource().getToken();
            
            // 1. 模拟意图识别
            token.throwIfCancelled();
            sendEvent(context, "token", Map.of("content", "好的，"));
            Thread.sleep(100);
            
            token.throwIfCancelled();
            sendEvent(context, "token", Map.of("content", "我来"));
            Thread.sleep(100);
            
            token.throwIfCancelled();
            sendEvent(context, "token", Map.of("content", "帮您"));
            Thread.sleep(100);
            
            // 2. 模拟工具调用
            token.throwIfCancelled();
            sendEvent(context, "tool_start", Map.of(
                    "toolName", "search",
                    "toolCallId", "call_001"
            ));
            Thread.sleep(500);
            
            token.throwIfCancelled();
            sendEvent(context, "tool_result", Map.of(
                    "toolCallId", "call_001",
                    "success", true,
                    "result", "找到了相关信息"
            ));
            
            // 3. 模拟生成响应
            String[] words = {"处理", "。", "根据", "查询", "结果", "，", "为您", "生成", "答案", "..."};
            for (String word : words) {
                token.throwIfCancelled();
                sendEvent(context, "token", Map.of("content", word));
                Thread.sleep(100);
            }
            
            // 4. 完成
            sendEvent(context, "completed", Map.of(
                    "runId", context.getRunId(),
                    "totalTokens", 50
            ));
            
            log.info("Agent execution completed: runId={}", context.getRunId());
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Agent execution interrupted: runId={}", context.getRunId());
            throw new RuntimeException("Execution interrupted", e);
        }
    }
    
    /**
     * 发送事件到队列
     */
    private void sendEvent(AgentRunContext context, String eventType, Object payload) {
        
        AgentEvent event = AgentEvent.builder()
                .eventId(context.nextEventId())
                .runId(context.getRunId())
                .eventType(eventType)
                .payload(payload)
                .timestamp(Instant.now())
                .build();
        
        context.offerEvent(event);
    }
}
