package com.example.sse.model;

/**
 * Agent Run 状态枚举
 */
public enum RunStatus {
    /**
     * 已创建
     */
    CREATED,
    
    /**
     * 运行中
     */
    RUNNING,
    
    /**
     * 取消中
     */
    CANCELLING,
    
    /**
     * 已完成
     */
    COMPLETED,
    
    /**
     * 已取消
     */
    CANCELLED,
    
    /**
     * 失败
     */
    FAILED,
    
    /**
     * 超时
     */
    TIMEOUT;
    
    /**
     * 判断是否为终态
     */
    public boolean isTerminal() {
        return this == COMPLETED || 
               this == CANCELLED || 
               this == FAILED || 
               this == TIMEOUT;
    }
}
