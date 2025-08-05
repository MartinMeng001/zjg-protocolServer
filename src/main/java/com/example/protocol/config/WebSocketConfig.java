package com.example.protocol.config;

import com.example.protocol.controller.DeviceWebSocketController;
import com.example.protocol.controller.DebugWebSocketController;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final DeviceWebSocketController deviceWebSocketController;
    private final DebugWebSocketController debugWebSocketController;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // 设备数据WebSocket
        registry.addHandler(deviceWebSocketController, "/ws/device")
                .setAllowedOrigins("*"); // 生产环境中应该限制具体域名

        // 调试数据WebSocket
        registry.addHandler(debugWebSocketController, "/ws/debug")
                .setAllowedOrigins("*"); // 生产环境中应该限制具体域名
    }
}