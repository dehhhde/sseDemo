package com.example.sse.manager.cancellation;

/**
 * 任务已取消异常
 */
public class TaskCancelledException extends RuntimeException {
    
    public TaskCancelledException(String message) {
        super(message);
    }
}
