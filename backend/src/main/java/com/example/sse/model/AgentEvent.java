package com.example.sse.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Agent 事件模型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentEvent {
    
    /**
     * 事件唯一ID（递增）
     */
    private Long eventId;
    
    /**
     * 关联的 Run ID
     */
    private String runId;
    
    /**
     * 事件类型: token, tool_start, tool_result, error, completed
     */
    private String eventType;
    
    /**
     * 事件数据负载
     */
    private Object payload;
    
    /**
     * 事件时间戳
     */
    private Instant timestamp;
    
    /**
     * 转换为 SSE 格式
     */
    public String toSseFormat() {
        ObjectMapper mapper = new ObjectMapper();
        try {
            String dataJson = mapper.writeValueAsString(payload);
            return String.format("id: %d\nevent: %s\ndata: %s\n\n",
                    eventId, eventType, dataJson);
        } catch (JsonProcessingException e) {
            return String.format("id: %d\nevent: error\ndata: {\"message\":\"Serialization error\"}\n\n",
                    eventId);
        }
    }
}
