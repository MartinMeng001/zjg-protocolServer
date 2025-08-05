package com.example.protocol.service;

import com.example.protocol.dto.DebugWebSocketMessage;
import com.example.protocol.protocol.model.ProtocolMessage;
import com.example.protocol.protocol.util.ByteUtils;
import com.example.protocol.protocol.util.CRCCalculator;
import com.example.protocol.protocol.util.EscapeProcessor;
import com.example.protocol.protocol.model.ProtocolConstants;
import com.example.protocol.server.manager.ConnectionManager;
import com.example.protocol.controller.DebugWebSocketController;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class DebugService {

    private final ConnectionManager connectionManager;
    private final DebugWebSocketController debugWebSocketController;

    /**
     * 编码数据为协议格式
     */
    public String encodeData(String dataType, String data) throws Exception {
        byte[] rawData;

        // 根据数据类型转换为字节数组
        switch (dataType.toLowerCase()) {
            case "json":
            case "text":
                rawData = data.getBytes(StandardCharsets.UTF_8);
                break;
            case "hex":
                rawData = hexStringToBytes(data);
                break;
            default:
                throw new IllegalArgumentException("不支持的数据类型: " + dataType);
        }

        // 使用协议编码器编码
        return encodeToProtocolFormat(rawData);
    }

    /**
     * 解码协议数据
     */
    public Map<String, Object> decodeData(String hexData) throws Exception {
        byte[] protocolData = hexStringToBytes(hexData);

        Map<String, Object> result = new HashMap<>();
        result.put("originalHex", hexData);
        result.put("originalLength", protocolData.length);

        try {
            // 解析协议帧
            ParseResult parseResult = parseProtocolFrame(protocolData);

            result.put("valid", parseResult.isValid());
            result.put("error", parseResult.getError());

            if (parseResult.isValid()) {
                byte[] decodedData = parseResult.getData();

                result.put("decodedHex", bytesToHexString(decodedData));
                result.put("decodedText", new String(decodedData, StandardCharsets.UTF_8));
                result.put("decodedLength", decodedData.length);
                result.put("crc", String.format("0x%08X", parseResult.getCrc()));
                result.put("calculatedCrc", String.format("0x%08X", parseResult.getCalculatedCrc()));
                result.put("crcValid", parseResult.isCrcValid());

                // 尝试解析为JSON
                try {
                    String textData = new String(decodedData, StandardCharsets.UTF_8);
                    if (textData.trim().startsWith("{") && textData.trim().endsWith("}")) {
                        result.put("jsonData", textData);
                        result.put("isJson", true);
                    } else {
                        result.put("isJson", false);
                    }
                } catch (Exception e) {
                    result.put("isJson", false);
                }
            }

        } catch (Exception e) {
            result.put("valid", false);
            result.put("error", "协议解析失败: " + e.getMessage());
            log.error("协议解析失败", e);
        }

        return result;
    }

    /**
     * 发送编码数据到设备
     */
    public boolean sendEncodedData(String connectionId, String hexData) throws Exception {
        if (!connectionManager.hasConnection(connectionId)) {
            return false;
        }

        byte[] protocolData = hexStringToBytes(hexData);

        // 直接发送原始字节数据
        var channel = connectionManager.getConnection(connectionId);
        if (channel != null && channel.isActive()) {
            ByteBuf buffer = Unpooled.wrappedBuffer(protocolData);
            channel.writeAndFlush(buffer);

            // 通知调试WebSocket
            String remoteAddress = channel.remoteAddress().toString();
            String textData = "";
            try {
                // 尝试解析数据内容用于显示
                var parseResult = parseProtocolFrame(protocolData);
                if (parseResult.isValid()) {
                    textData = new String(parseResult.getData(), StandardCharsets.UTF_8);
                }
            } catch (Exception e) {
                textData = "[解析失败]";
            }

            debugWebSocketController.broadcastDebugMessage(
                    DebugWebSocketMessage.createSent(connectionId, remoteAddress,
                            hexData, textData, protocolData.length)
            );

            return true;
        }

        return false;
    }

    /**
     * 处理接收到的原始数据（供MessageHandler调用）
     */
    public void handleReceivedData(String connectionId, String remoteAddress, byte[] rawData) {
        try {
            String hexData = bytesToHexString(rawData);
            String textData = "";

            // 尝试解析为文本
            try {
                textData = new String(rawData, StandardCharsets.UTF_8);
            } catch (Exception e) {
                textData = "[二进制数据]";
            }

            // 广播到调试WebSocket
            debugWebSocketController.broadcastDebugMessage(
                    DebugWebSocketMessage.createReceived(connectionId, remoteAddress,
                            hexData, textData, rawData.length)
            );

        } catch (Exception e) {
            log.error("处理接收数据失败", e);
        }
    }

    /**
     * 处理发送的协议消息数据（供编码器调用）
     */
    public void handleSentProtocolMessage(String connectionId, String remoteAddress,
                                          ProtocolMessage message, byte[] encodedData) {
        try {
            String hexData = bytesToHexString(encodedData);
            String textData = new String(message.getData(), StandardCharsets.UTF_8);

            debugWebSocketController.broadcastDebugMessage(
                    DebugWebSocketMessage.createSent(connectionId, remoteAddress,
                            hexData, textData, encodedData.length)
            );

        } catch (Exception e) {
            log.error("处理发送数据失败", e);
        }
    }

    /**
     * 将数据编码为协议格式
     */
    private String encodeToProtocolFormat(byte[] data) throws Exception {
        // 计算CRC
        long crc = CRCCalculator.calculateCRC32(data);
        byte[] crcBytes = ByteUtils.intToBytes((int)crc, true);

        // 组合数据和CRC
        byte[] payload = new byte[data.length + crcBytes.length];
        System.arraycopy(data, 0, payload, 0, data.length);
        System.arraycopy(crcBytes, 0, payload, data.length, crcBytes.length);

        // 转义处理
        byte[] escapedPayload = EscapeProcessor.escape(payload);

        // 构建完整报文
        ByteBuf buffer = Unpooled.buffer();

        // 开始字节
        buffer.writeByte(ProtocolConstants.START_BYTE);

        // 长度字段（转义前的长度）
        byte[] lengthBytes = ByteUtils.shortToBytes(payload.length, true);
        buffer.writeBytes(lengthBytes);

        // 转义后的数据
        buffer.writeBytes(escapedPayload);

        // 结束字节
        buffer.writeByte(ProtocolConstants.END_BYTE);

        // 转换为字节数组并返回HEX字符串
        byte[] result = new byte[buffer.readableBytes()];
        buffer.readBytes(result);
        buffer.release();

        return bytesToHexString(result);
    }

    /**
     * 解析协议帧
     */
    private ParseResult parseProtocolFrame(byte[] data) throws Exception {
        if (data.length < 8) { // 最小帧长度
            return ParseResult.error("数据长度不足");
        }

        int pos = 0;

        // 查找开始字节
        while (pos < data.length && data[pos] != ProtocolConstants.START_BYTE) {
            pos++;
        }

        if (pos >= data.length - 7) {
            return ParseResult.error("未找到有效的开始字节");
        }

        pos++; // 跳过开始字节

        // 读取长度字段
        if (pos + 2 > data.length) {
            return ParseResult.error("长度字段不完整");
        }

        int expectedLength = ByteUtils.bytesToShort(data, pos, true);
        pos += 2;

        // 查找结束字节位置
        int endPos = data.length - 1;
        while (endPos >= pos && data[endPos] != ProtocolConstants.END_BYTE) {
            endPos--;
        }

        if (endPos < pos) {
            return ParseResult.error("未找到结束字节");
        }

        // 提取转义后的数据
        byte[] escapedData = new byte[endPos - pos];
        System.arraycopy(data, pos, escapedData, 0, escapedData.length);

        // 逆转义
        byte[] unescapedData = EscapeProcessor.unescape(escapedData);

        if (unescapedData.length != expectedLength) {
            return ParseResult.error(String.format("数据长度不匹配，期望%d，实际%d",
                    expectedLength, unescapedData.length));
        }

        if (unescapedData.length < 4) {
            return ParseResult.error("数据太短，无法包含CRC");
        }

        // 分离数据和CRC
        int dataLength = unescapedData.length - 4;
        byte[] messageData = new byte[dataLength];
        byte[] crcBytes = new byte[4];

        System.arraycopy(unescapedData, 0, messageData, 0, dataLength);
        System.arraycopy(unescapedData, dataLength, crcBytes, 0, 4);

        // 验证CRC
        long calculatedCrc = CRCCalculator.calculateCRC32(messageData);
        long receivedCrc = ByteUtils.bytesToInt(crcBytes, 0, true) & 0xFFFFFFFFL;

        return ParseResult.success(messageData, receivedCrc, calculatedCrc);
    }

    /**
     * HEX字符串转字节数组
     */
    private byte[] hexStringToBytes(String hexString) {
        // 移除空格和其他分隔符
        String cleanHex = hexString.replaceAll("[^0-9A-Fa-f]", "");

        if (cleanHex.length() % 2 != 0) {
            throw new IllegalArgumentException("HEX字符串长度必须为偶数");
        }

        byte[] bytes = new byte[cleanHex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(cleanHex.substring(i * 2, i * 2 + 2), 16);
        }

        return bytes;
    }

    /**
     * 字节数组转HEX字符串
     */
    private String bytesToHexString(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }

    /**
     * 解析结果类
     */
    private static class ParseResult {
        private final boolean valid;
        private final String error;
        private final byte[] data;
        private final long crc;
        private final long calculatedCrc;

        private ParseResult(boolean valid, String error, byte[] data, long crc, long calculatedCrc) {
            this.valid = valid;
            this.error = error;
            this.data = data;
            this.crc = crc;
            this.calculatedCrc = calculatedCrc;
        }

        public static ParseResult success(byte[] data, long crc, long calculatedCrc) {
            return new ParseResult(true, null, data, crc, calculatedCrc);
        }

        public static ParseResult error(String error) {
            return new ParseResult(false, error, null, 0, 0);
        }

        public boolean isValid() { return valid; }
        public String getError() { return error; }
        public byte[] getData() { return data; }
        public long getCrc() { return crc; }
        public long getCalculatedCrc() { return calculatedCrc; }
        public boolean isCrcValid() { return crc == calculatedCrc; }
    }
}