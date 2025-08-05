package com.example.protocol.controller;

import com.example.protocol.dto.DebugWebSocketMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Controller
@Slf4j
@RequiredArgsConstructor
public class DebugWebSocketController extends TextWebSocketHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ConcurrentMap<String, WebSocketSession> debugSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        debugSessions.put(session.getId(), session);
        log.info("调试WebSocket连接建立: {}", session.getId());

        // 发送连接成功消息
        DebugWebSocketMessage welcomeMessage = new DebugWebSocketMessage();
        welcomeMessage.setType("CONNECTED");
        welcomeMessage.setTimestamp(System.currentTimeMillis());

        try {
            String message = objectMapper.writeValueAsString(welcomeMessage);
            session.sendMessage(new TextMessage(message));
        } catch (Exception e) {
            log.error("发送欢迎消息失败", e);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        debugSessions.remove(session.getId());
        log.info("调试WebSocket连接关闭: {} ({})", session.getId(), status.toString());
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("调试WebSocket传输错误: {}", session.getId(), exception);
        debugSessions.remove(session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // 处理来自前端的消息（如果需要）
        String payload = message.getPayload();
        log.debug("收到调试WebSocket消息: {}", payload);

        // 这里可以处理前端发送的控制命令
        // 比如开始/停止监控、过滤设置等
    }

    /**
     * 广播调试消息到所有连接的调试客户端
     */
    public void broadcastDebugMessage(DebugWebSocketMessage debugMessage) {
        if (debugSessions.isEmpty()) {
            return; // 没有调试客户端连接，直接返回
        }

        String message;
        try {
            message = objectMapper.writeValueAsString(debugMessage);
        } catch (Exception e) {
            log.error("序列化调试消息失败", e);
            return;
        }

        // 广播到所有调试客户端
        debugSessions.values().removeIf(session -> {
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(message));
                    return false; // 保留这个session
                } else {
                    return true; // 移除这个session
                }
            } catch (Exception e) {
                log.error("发送调试WebSocket消息失败: {}", session.getId(), e);
                return true; // 移除这个session
            }
        });
    }

    /**
     * 发送错误消息
     */
    public void broadcastError(String error) {
        broadcastDebugMessage(DebugWebSocketMessage.createError(error));
    }

    /**
     * 获取连接的调试客户端数量
     */
    public int getDebugClientCount() {
        return debugSessions.size();
    }

    /**
     * 发送原始数据接收事件
     */
    public void sendRawDataReceived(String connectionId, String remoteAddress, byte[] data) {
        try {
            StringBuilder hexBuilder = new StringBuilder();
            StringBuilder textBuilder = new StringBuilder();

            for (byte b : data) {
                hexBuilder.append(String.format("%02X ", b));
            }

            // 尝试转换为文本
            try {
                String text = new String(data, java.nio.charset.StandardCharsets.UTF_8);
                textBuilder.append(text);
            } catch (Exception e) {
                textBuilder.append("[二进制数据]");
            }

            DebugWebSocketMessage message = new DebugWebSocketMessage(
                    "RAW_RECEIVED", "IN", connectionId, remoteAddress,
                    hexBuilder.toString().trim(), textBuilder.toString(),
                    data.length, System.currentTimeMillis(), null
            );

            broadcastDebugMessage(message);

        } catch (Exception e) {
            log.error("发送原始数据接收事件失败", e);
        }
    }

    /**
     * 发送原始数据发送事件
     */
    public void sendRawDataSent(String connectionId, String remoteAddress, byte[] data) {
        try {
            StringBuilder hexBuilder = new StringBuilder();
            StringBuilder textBuilder = new StringBuilder();

            for (byte b : data) {
                hexBuilder.append(String.format("%02X ", b));
            }

            // 尝试转换为文本
            try {
                String text = new String(data, java.nio.charset.StandardCharsets.UTF_8);
                textBuilder.append(text);
            } catch (Exception e) {
                textBuilder.append("[二进制数据]");
            }

            DebugWebSocketMessage message = new DebugWebSocketMessage(
                    "RAW_SENT", "OUT", connectionId, remoteAddress,
                    hexBuilder.toString().trim(), textBuilder.toString(),
                    data.length, System.currentTimeMillis(), null
            );

            broadcastDebugMessage(message);

        } catch (Exception e) {
            log.error("发送原始数据发送事件失败", e);
        }
    }

    /**
     * 发送连接状态变化事件
     */
    public void sendConnectionStatusChange(String connectionId, String remoteAddress, String status, String reason) {
        try {
            DebugWebSocketMessage message = new DebugWebSocketMessage();
            message.setType("CONNECTION_STATUS");
            message.setDirection(status.equals("CONNECTED") ? "IN" : "OUT");
            message.setConnectionId(connectionId);
            message.setRemoteAddress(remoteAddress);
            message.setHexData("");
            message.setTextData(reason);
            message.setDataLength(0);
            message.setTimestamp(System.currentTimeMillis());
            message.setError(status.equals("ERROR") ? reason : null);

            broadcastDebugMessage(message);

        } catch (Exception e) {
            log.error("发送连接状态变化事件失败", e);
        }
    }

    /**
     * 发送协议解析事件
     */
    public void sendProtocolParseEvent(String connectionId, String remoteAddress, boolean success, String error, Object parsedData) {
        try {
            DebugWebSocketMessage message = new DebugWebSocketMessage();
            message.setType("PROTOCOL_PARSE");
            message.setDirection("IN");
            message.setConnectionId(connectionId);
            message.setRemoteAddress(remoteAddress);
            message.setHexData("");
            message.setTextData(parsedData != null ? objectMapper.writeValueAsString(parsedData) : "");
            message.setDataLength(0);
            message.setTimestamp(System.currentTimeMillis());
            message.setError(success ? null : error);

            broadcastDebugMessage(message);

        } catch (Exception e) {
            log.error("发送协议解析事件失败", e);
        }
    }

    /**
     * 发送设备心跳事件
     */
    public void sendHeartbeatEvent(String deviceId, String connectionId, String remoteAddress) {
        try {
            DebugWebSocketMessage message = new DebugWebSocketMessage();
            message.setType("HEARTBEAT");
            message.setDirection("IN");
            message.setConnectionId(connectionId);
            message.setRemoteAddress(remoteAddress);
            message.setHexData("");
            message.setTextData("设备心跳: " + deviceId);
            message.setDataLength(0);
            message.setTimestamp(System.currentTimeMillis());
            message.setError(null);

            broadcastDebugMessage(message);

        } catch (Exception e) {
            log.error("发送设备心跳事件失败", e);
        }
    }

    /**
     * 发送统计信息
     */
    public void sendStatistics() {
        try {
            DebugWebSocketMessage message = new DebugWebSocketMessage();
            message.setType("STATISTICS");
            message.setDirection("");
            message.setConnectionId("");
            message.setRemoteAddress("");
            message.setHexData("");
            message.setTextData("调试客户端数量: " + debugSessions.size());
            message.setDataLength(debugSessions.size());
            message.setTimestamp(System.currentTimeMillis());
            message.setError(null);

            broadcastDebugMessage(message);

        } catch (Exception e) {
            log.error("发送统计信息失败", e);
        }
    }

    /**
     * 发送自定义调试消息
     */
    public void sendCustomMessage(String type, String content) {
        try {
            DebugWebSocketMessage message = new DebugWebSocketMessage();
            message.setType(type);
            message.setDirection("");
            message.setConnectionId("");
            message.setRemoteAddress("");
            message.setHexData("");
            message.setTextData(content);
            message.setDataLength(0);
            message.setTimestamp(System.currentTimeMillis());
            message.setError(null);

            broadcastDebugMessage(message);

        } catch (Exception e) {
            log.error("发送自定义调试消息失败", e);
        }
    }

    /**
     * 关闭所有调试连接
     */
    public void closeAllConnections() {
        debugSessions.values().forEach(session -> {
            try {
                if (session.isOpen()) {
                    session.close();
                }
            } catch (Exception e) {
                log.error("关闭调试WebSocket连接失败", e);
            }
        });
        debugSessions.clear();
    }

    /**
     * 检查是否有活跃的调试客户端
     */
    public boolean hasActiveClients() {
        return !debugSessions.isEmpty();
    }

    /**
     * 获取所有活跃的会话ID
     */
    public java.util.Set<String> getActiveSessionIds() {
        return debugSessions.keySet();
    }
}