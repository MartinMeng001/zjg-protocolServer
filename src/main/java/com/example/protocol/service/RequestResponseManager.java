package com.example.protocol.service;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.*;

@Component
@Slf4j
public class RequestResponseManager {

    // 存储待处理的请求，key格式: deviceId:cmdType:subType
    private final Map<String, CompletableFuture<JsonNode>> pendingRequests = new ConcurrentHashMap<>();

    // 默认超时时间(秒)
    private static final long DEFAULT_TIMEOUT_SECONDS = 30L;

    /**
     * 创建请求键
     * @param deviceId 设备ID
     * @param cmdType 命令类型 (如: Week, system, Mon等)
     * @param subType 子类型 (如: rd, wr, updat, setsys等)
     * @return 请求键
     */
    public String createRequestKey(String deviceId, String cmdType, String subType) {
        if (subType != null && !subType.isEmpty()) {
            return deviceId + ":" + cmdType + ":" + subType;
        }
        return deviceId + ":" + cmdType;
    }

    /**
     * 等待设备响应
     * @param deviceId 设备ID
     * @param cmdType 命令类型
     * @param subType 子类型
     * @param timeoutSeconds 超时时间(秒)
     * @return CompletableFuture包装的响应数据
     */
    public CompletableFuture<JsonNode> waitForResponse(String deviceId, String cmdType, String subType, long timeoutSeconds) {
        String key = createRequestKey(deviceId, cmdType, subType);
        CompletableFuture<JsonNode> future = new CompletableFuture<>();

        // 如果已经有相同的请求在等待，先取消之前的请求
        CompletableFuture<JsonNode> existingFuture = pendingRequests.put(key, future);
        if (existingFuture != null && !existingFuture.isDone()) {
            existingFuture.completeExceptionally(new InterruptedException("Replaced by new request"));
            log.debug("Replaced existing request for key: {}", key);
        }

        // 设置超时处理
        CompletableFuture.delayedExecutor(timeoutSeconds, TimeUnit.SECONDS).execute(() -> {
            CompletableFuture<JsonNode> removed = pendingRequests.remove(key);
            if (removed != null && !removed.isDone()) {
                removed.completeExceptionally(new TimeoutException("Request timeout after " + timeoutSeconds + " seconds"));
                log.warn("Request timeout for key: {}", key);
            }
        });

        log.debug("Created request future for key: {}", key);
        return future;
    }

    /**
     * 等待设备响应(使用默认超时时间)
     */
    public CompletableFuture<JsonNode> waitForResponse(String deviceId, String cmdType, String subType) {
        return waitForResponse(deviceId, cmdType, subType, DEFAULT_TIMEOUT_SECONDS);
    }

    /**
     * 等待设备响应(无子类型)
     */
    public CompletableFuture<JsonNode> waitForResponse(String deviceId, String cmdType, long timeoutSeconds) {
        return waitForResponse(deviceId, cmdType, null, timeoutSeconds);
    }

    /**
     * 等待设备响应(无子类型，默认超时)
     */
    public CompletableFuture<JsonNode> waitForResponse(String deviceId, String cmdType) {
        return waitForResponse(deviceId, cmdType, null, DEFAULT_TIMEOUT_SECONDS);
    }

    /**
     * 完成请求，返回响应数据
     * @param deviceId 设备ID
     * @param cmdType 命令类型
     * @param subType 子类型
     * @param responseData 响应数据
     * @return 是否成功完成请求
     */
    public boolean completeRequest(String deviceId, String cmdType, String subType, JsonNode responseData) {
        String key = createRequestKey(deviceId, cmdType, subType);
        CompletableFuture<JsonNode> future = pendingRequests.remove(key);

        if (future != null && !future.isDone()) {
            future.complete(responseData);
            log.debug("Completed request for key: {} with data", key);
            return true;
        } else {
            log.debug("No pending request found for key: {}", key);
            return false;
        }
    }

    /**
     * 完成请求(无子类型)
     */
    public boolean completeRequest(String deviceId, String cmdType, JsonNode responseData) {
        return completeRequest(deviceId, cmdType, null, responseData);
    }

    /**
     * 取消请求
     * @param deviceId 设备ID
     * @param cmdType 命令类型
     * @param subType 子类型
     * @param reason 取消原因
     * @return 是否成功取消
     */
    public boolean cancelRequest(String deviceId, String cmdType, String subType, String reason) {
        String key = createRequestKey(deviceId, cmdType, subType);
        CompletableFuture<JsonNode> future = pendingRequests.remove(key);

        if (future != null && !future.isDone()) {
            future.completeExceptionally(new InterruptedException(reason));
            log.debug("Cancelled request for key: {} with reason: {}", key, reason);
            return true;
        }
        return false;
    }

    /**
     * 取消请求(无子类型)
     */
    public boolean cancelRequest(String deviceId, String cmdType, String reason) {
        return cancelRequest(deviceId, cmdType, null, reason);
    }

    /**
     * 检查是否有待处理的请求
     * @param deviceId 设备ID
     * @param cmdType 命令类型
     * @param subType 子类型
     * @return 是否有待处理的请求
     */
    public boolean hasPendingRequest(String deviceId, String cmdType, String subType) {
        String key = createRequestKey(deviceId, cmdType, subType);
        return pendingRequests.containsKey(key);
    }

    /**
     * 获取当前待处理请求数量
     */
    public int getPendingRequestCount() {
        return pendingRequests.size();
    }

    /**
     * 清理所有待处理的请求(通常在服务关闭时调用)
     */
    public void clearAllRequests() {
        pendingRequests.values().forEach(future -> {
            if (!future.isDone()) {
                future.completeExceptionally(new InterruptedException("Service shutdown"));
            }
        });
        pendingRequests.clear();
        log.info("Cleared all pending requests");
    }

    /**
     * 处理设备离线，取消该设备的所有待处理请求
     * @param deviceId 设备ID
     */
    public void handleDeviceOffline(String deviceId) {
        pendingRequests.entrySet().removeIf(entry -> {
            String key = entry.getKey();
            if (key.startsWith(deviceId + ":")) {
                CompletableFuture<JsonNode> future = entry.getValue();
                if (!future.isDone()) {
                    future.completeExceptionally(new InterruptedException("Device offline"));
                }
                return true;
            }
            return false;
        });
        log.info("Cancelled all pending requests for offline device: {}", deviceId);
    }
}
