package com.example.protocol.controller;

import com.example.protocol.dto.MessageResponse;
import com.example.protocol.dto.DebugEncodeRequest;
import com.example.protocol.dto.DebugDecodeRequest;
import com.example.protocol.dto.DebugSendRequest;
import com.example.protocol.service.DebugService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/debug")
@RequiredArgsConstructor
@Slf4j
public class DebugController {

    private final DebugService debugService;

    /**
     * 编码数据 - 将原始数据编码为协议格式
     */
    @PostMapping("/encode")
    public ResponseEntity<MessageResponse> encodeData(@Valid @RequestBody DebugEncodeRequest request) {
        try {
            log.info("调试编码请求: dataType={}, data={}", request.getDataType(), request.getData());

            String encodedHex = debugService.encodeData(request.getDataType(), request.getData());

            return ResponseEntity.ok(MessageResponse.success("数据编码成功",
                    Map.of(
                            "originalData", request.getData(),
                            "dataType", request.getDataType(),
                            "encodedHex", encodedHex,
                            "encodedLength", encodedHex.replace(" ", "").length() / 2
                    )
            ));

        } catch (Exception e) {
            log.error("数据编码失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("数据编码失败: " + e.getMessage()));
        }
    }

    /**
     * 解码数据 - 将协议格式数据解码为原始数据
     */
    @PostMapping("/decode")
    public ResponseEntity<MessageResponse> decodeData(@Valid @RequestBody DebugDecodeRequest request) {
        try {
            log.info("调试解码请求: hex={}", request.getHexData());

            var decodedResult = debugService.decodeData(request.getHexData());

            return ResponseEntity.ok(MessageResponse.success("数据解码成功", decodedResult));

        } catch (Exception e) {
            log.error("数据解码失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("数据解码失败: " + e.getMessage()));
        }
    }

    /**
     * 发送编码数据到设备
     */
    @PostMapping("/send")
    public ResponseEntity<MessageResponse> sendEncodedData(@Valid @RequestBody DebugSendRequest request) {
        try {
            log.info("调试发送请求: connectionId={}, hex={}", request.getConnectionId(), request.getHexData());

            boolean success = debugService.sendEncodedData(request.getConnectionId(), request.getHexData());

            if (success) {
                return ResponseEntity.ok(MessageResponse.success("编码数据发送成功",
                        Map.of(
                                "connectionId", request.getConnectionId(),
                                "hexData", request.getHexData(),
                                "timestamp", System.currentTimeMillis()
                        )
                ));
            } else {
                return ResponseEntity.badRequest()
                        .body(MessageResponse.error("连接不存在或发送失败"));
            }

        } catch (Exception e) {
            log.error("发送编码数据失败", e);
            return ResponseEntity.internalServerError()
                    .body(MessageResponse.error("发送编码数据失败: " + e.getMessage()));
        }
    }

    /**
     * 获取调试接口使用说明
     */
    @GetMapping("/help")
    public ResponseEntity<MessageResponse> getDebugHelp() {
        Map<String, Object> help = new HashMap<>();

        help.put("编码接口", Map.of(
                "url", "POST /api/debug/encode",
                "description", "将原始数据编码为协议格式的HEX字符串",
                "parameters", Map.of(
                        "dataType", "数据类型: json|text|hex",
                        "data", "原始数据内容"
                ),
                "example", Map.of(
                        "dataType", "json",
                        "data", "{\"ID\":\"865357065355578\",\"CMD\":\"system\",\"class\":\"updat\"}"
                )
        ));

        help.put("解码接口", Map.of(
                "url", "POST /api/debug/decode",
                "description", "将协议格式的HEX字符串解码为原始数据",
                "parameters", Map.of(
                        "hexData", "协议格式的HEX字符串"
                ),
                "example", Map.of(
                        "hexData", "7E003B7B224944223A22383635333537303635333535353738222C22434D44223A2273797374656D222C22636C617373223A22757064617422227D12345678 7D"
                )
        ));

        help.put("发送接口", Map.of(
                "url", "POST /api/debug/send",
                "description", "直接发送协议格式的HEX数据到指定设备连接",
                "parameters", Map.of(
                        "connectionId", "设备连接ID",
                        "hexData", "协议格式的HEX字符串"
                )
        ));

        help.put("实时监控", Map.of(
                "websocket", "ws://localhost:8081/ws/debug",
                "description", "通过WebSocket实时接收设备原始数据的HEX格式"
        ));

        return ResponseEntity.ok(MessageResponse.success("调试接口使用说明", help));
    }
}
