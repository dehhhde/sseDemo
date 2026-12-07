package com.example.sse.controller;

import com.example.sse.manager.connection.SseConnectionManager;
import com.example.sse.manager.run.AgentRunManager;
import com.example.sse.model.AgentEvent;
import com.example.sse.model.AgentRunContext;
import com.example.sse.model.RunStatus;
import com.example.sse.service.AgentService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Agent 控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AgentController {
    
    private final AgentRunManager runManager;
    private final SseConnectionManager connectionManager;
    private final AgentService agentService;
    private final ExecutorService executorService = Executors.newCachedThreadPool();
    
    /**
     * 创建并连接 Agent Run
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(@RequestBody ChatRequest request) {
        
        log.info("Received chat request: conversationId={}, message={}", 
                request.getConversationId(), request.getMessage());
        
        // 1. 创建 Run
        AgentRunContext context = runManager.createRun(
                request.getConversationId(),
                "demo_user", // 实际应从认证信息获取
                "demo_tenant"
        );
        
        // 2. 创建 SSE Emitter
        SseEmitter emitter = new SseEmitter(120_000L); // 2分钟超时
        
        // 3. 注册连接
        String connectionId = connectionManager.register(
                context.getRunId(),
                "demo_user",
                emitter
        );
        context.getActiveConnections().add(connectionId);
        
        // 4. 异步执行 Agent
        executorService.submit(() -> {
            try {
                // 执行 Agent
                agentService.executeAgent(context, request.getMessage());
                
                // 持续发送事件
                sendEvents(context, emitter);
                
                // 完成
                runManager.complete(context.getRunId(), RunStatus.COMPLETED);
                emitter.complete();
                
            } catch (Exception e) {
                log.error("Error executing agent: runId={}", context.getRunId(), e);
                
                try {
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data("{\"message\":\"" + e.getMessage() + "\"}"));
                } catch (IOException ex) {
                    log.error("Error sending error event", ex);
                }
                
                runManager.complete(context.getRunId(), RunStatus.FAILED);
                emitter.completeWithError(e);
            }
        });
        
        return emitter;
    }
    
    /**
     * 取消 Run
     */
    @PostMapping("/runs/{runId}/cancel")
    public ResponseEntity<Void> cancelRun(@PathVariable String runId) {
        
        log.info("Cancel request received: runId={}", runId);
        
        runManager.cancel(runId, "user_requested");
        
        return ResponseEntity.ok().build();
    }
    
    /**
     * 获取 Run 状态
     */
    @GetMapping("/runs/{runId}/status")
    public ResponseEntity<RunStatusResponse> getRunStatus(@PathVariable String runId) {
        
        AgentRunContext context = runManager.getRunContext(runId);
        
        if (context == null) {
            return ResponseEntity.notFound().build();
        }
        
        RunStatusResponse response = new RunStatusResponse();
        response.setRunId(context.getRunId());
        response.setStatus(context.getStatus().name());
        response.setActiveConnections(context.getActiveConnections().size());
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * 持续发送事件
     */
    private void sendEvents(AgentRunContext context, SseEmitter emitter) throws IOException {
        
        while (!context.getStatus().isTerminal()) {
            
            AgentEvent event = context.pollEvent();
            
            if (event != null) {
                emitter.send(SseEmitter.event()
                        .id(String.valueOf(event.getEventId()))
                        .name(event.getEventType())
                        .data(event.getPayload()));
                
                log.debug("Event sent: runId={}, eventType={}, eventId={}", 
                        context.getRunId(), event.getEventType(), event.getEventId());
            } else {
                // 没有事件，短暂休眠
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }
    
    @Data
    public static class ChatRequest {
        private String conversationId;
        private String message;
    }
    
    @Data
    public static class RunStatusResponse {
        private String runId;
        private String status;
        private int activeConnections;
    }
}
