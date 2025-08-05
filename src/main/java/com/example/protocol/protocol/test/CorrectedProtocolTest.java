package com.example.protocol.protocol.test;

import com.example.protocol.protocol.codec.ProtocolDecoder;
import com.example.protocol.protocol.model.ProtocolMessage;
import com.example.protocol.protocol.util.ByteUtils;
import com.example.protocol.protocol.util.CRCCalculator;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;

import java.nio.charset.StandardCharsets;

/**
 * 修正后的协议测试程序
 * 专门测试你提供的具体数据包
 */
public class CorrectedProtocolTest {

//    public static void main(String[] args) {
//        // 你提供的具体数据包
//        String hexData = "7e 02 11 7b 22 6c 6f 6e 22 3a 20 22 45 31 31 38 30 32 2e 30 37 31 31 32 22 2c 20 22 44 32 22 3a 20 31 2c 20 22 73 74 61 74 75 73 43 22 3a 20 22 20 30 22 2c 20 22 44 69 73 74 4e 6f 77 22 3a 20 30 2c 20 22 64 69 73 74 61 6e 63 65 22 3a 20 34 35 36 39 2c 20 22 56 65 72 41 22 3a 20 22 56 32 2e 30 41 22 2c 20 22 73 70 64 22 3a 20 22 30 2e 30 30 22 2c 20 22 43 31 22 3a 20 30 2e 31 2c 20 22 43 32 22 3a 20 30 2e 31 2c 20 22 43 30 61 22 3a 20 30 2c 20 22 54 61 22 3a 20 30 2c 20 22 4d 73 22 3a 20 32 2c 20 22 43 4d 44 22 3a 20 22 73 74 73 74 65 6d 22 2c 20 22 43 30 22 3a 20 30 2e 31 2c 20 22 49 44 22 3a 20 22 44 42 32 35 30 37 30 30 30 31 22 2c 20 22 56 65 72 43 22 3a 20 22 56 32 2e 30 43 22 2c 20 22 56 22 3a 20 32 33 2e 38 2c 20 22 6c 6f 63 22 3a 20 31 2c 20 22 6c 6f 6e 43 22 3a 20 22 20 30 2e 30 30 30 30 30 30 22 2c 20 22 6d 61 63 31 22 3a 20 22 30 30 22 2c 20 22 73 74 61 74 75 73 22 3a 20 22 41 22 2c 20 22 56 30 61 22 3a 20 30 2c 20 22 6c 61 74 43 22 3a 20 22 20 30 2e 30 30 30 30 30 30 22 2c 20 22 6c 61 74 22 3a 20 22 4e 33 36 35 30 2e 30 39 34 36 38 22 2c 20 22 43 32 61 22 3a 20 30 2c 20 22 54 31 22 3a 20 32 35 2e 36 2c 20 22 54 32 22 3a 20 32 35 2e 36 2c 20 22 43 31 61 22 3a 20 30 2c 20 22 54 30 61 22 3a 20 30 2c 20 22 63 68 61 6e 6e 65 6c 22 3a 20 22 31 30 22 2c 20 22 4d 6f 64 65 22 3a 20 30 2c 20 22 43 4c 65 6e 22 3a 20 31 2c 20 22 6d 61 63 32 22 3a 20 22 35 36 22 2c 20 22 57 32 22 3a 20 30 2c 20 22 57 30 22 3a 20 30 2c 20 22 57 31 22 3a 20 30 2c 20 22 56 61 22 3a 20 30 2c 20 22 56 30 22 3a 20 32 32 2e 39 2c 20 22 44 31 22 3a 20 31 2c 20 22 44 30 22 3a 20 31 5c 7d 31 17 9a e5 7d";
//
//        CorrectedProtocolTest test = new CorrectedProtocolTest();
//        test.testSpecificData(hexData);
//    }

//    public void testSpecificData(String hexData) {
//        System.out.println("=== 协议数据包解析测试 ===");
//        System.out.println("测试数据: " + hexData.substring(0, Math.min(100, hexData.length())) + "...");
//        System.out.println();
//
//        try {
//            // 1. 转换数据
//            byte[] rawData = hexStringToByteArray(hexData);
//            System.out.println("步骤1: 数据转换");
//            System.out.println("原始数据长度: " + rawData.length + " 字节");
//
//            // 2. 手动分析协议结构
//            manualParseProtocol(rawData);
//
//            // 3. 使用解码器测试
//            System.out.println("步骤3: 使用协议解码器测试");
//            testWithDecoder(rawData);
//
//        } catch (Exception e) {
//            System.out.println("❌ 测试过程异常: " + e.getMessage());
//            e.printStackTrace();
//        }
//    }

    /**
     * 手动解析协议（用于验证解码器的正确性）
     */
    private void manualParseProtocol(byte[] data) {
        System.out.println("步骤2: 手动协议解析");

        if (data.length < 8) {
            System.out.println("❌ 数据包长度不足");
            return;
        }

        // 检查协议头尾
        System.out.printf("开始字节: 0x%02X %s\n", data[0],
                data[0] == (byte)0x7E ? "✅" : "❌");
        System.out.printf("结束字节: 0x%02X %s\n", data[data.length-1],
                data[data.length-1] == (byte)0x7D ? "✅" : "❌");

        // 长度字段（大端序）
        int declaredLength = ((data[1] & 0xFF) << 8) | (data[2] & 0xFF);
        System.out.println("声明长度: " + declaredLength + " 字节");

        // 提取并逆转义数据部分
        byte[] escapedData = new byte[data.length - 4]; // 去掉头尾
        System.arraycopy(data, 3, escapedData, 0, data.length - 4);

        byte[] unescapedData = performUnescape(escapedData);
        System.out.println("逆转义后长度: " + unescapedData.length + " 字节");
        System.out.println("长度匹配: " + (unescapedData.length == declaredLength ? "✅" : "❌"));

        if (unescapedData.length < 4) {
            System.out.println("❌ 逆转义后数据不足以包含CRC");
            return;
        }

        // 分离JSON数据和CRC
        int jsonLength = unescapedData.length - 4;
        byte[] jsonBytes = new byte[jsonLength];
        byte[] crcBytes = new byte[4];

        System.arraycopy(unescapedData, 0, jsonBytes, 0, jsonLength);
        System.arraycopy(unescapedData, jsonLength, crcBytes, 0, 4);

        // 解析JSON
        String jsonString = new String(jsonBytes, StandardCharsets.UTF_8);
        System.out.println("JSON长度: " + jsonLength + " 字节");
        System.out.println("JSON内容: " + jsonString);
        //System.out.println("JSON内容: " + jsonString.substring(0, Math.min(100, jsonString.length())) + "...");

        // CRC验证
        long receivedCrc = ByteUtils.bytesToInt(crcBytes, 0, true) & 0xFFFFFFFFL;
        long calculatedCrc = CRCCalculator.calculateCRC32(jsonBytes);

        System.out.printf("接收CRC: 0x%08X\n", receivedCrc);
        System.out.printf("计算CRC: 0x%08X\n", calculatedCrc);
        System.out.println("CRC验证: " + (receivedCrc == calculatedCrc ? "✅ 通过" : "❌ 失败"));

        // JSON格式验证
        try {
            // 简单的JSON有效性检查
            if (jsonString.trim().startsWith("{") && jsonString.trim().endsWith("}")) {
                System.out.println("JSON格式: ✅ 基本有效");

                // 提取关键字段
                if (jsonString.contains("\"ID\"")) {
                    String id = extractSimpleJsonValue(jsonString, "ID");
                    System.out.println("设备ID: " + id);
                }
                if (jsonString.contains("\"CMD\"")) {
                    String cmd = extractSimpleJsonValue(jsonString, "CMD");
                    System.out.println("命令: " + cmd);
                }
            } else {
                System.out.println("JSON格式: ❌ 格式错误");
            }
        } catch (Exception e) {
            System.out.println("JSON格式: ❌ 解析异常 - " + e.getMessage());
        }

        System.out.println();
    }

    /**
     * 使用协议解码器测试
     */
//    private void testWithDecoder(byte[] data) {
//        EmbeddedChannel channel = new EmbeddedChannel(new ProtocolDecoder());
//
//        try {
//            ByteBuf buffer = Unpooled.wrappedBuffer(data);
//            channel.writeInbound(buffer);
//
//            ProtocolMessage result = channel.readInbound();
//
//            if (result != null) {
//                System.out.println("✅ 协议解码器解析成功！");
//
//                byte[] decodedData = result.getData();
//                String decodedJson = new String(decodedData, StandardCharsets.UTF_8);
//
//                System.out.println("解码数据长度: " + decodedData.length + " 字节");
//                System.out.println("解码JSON: " + decodedJson.substring(0, Math.min(200, decodedJson.length())) + "...");
//
//                // CRC验证
//                long receivedCrc = result.getCrc();
//                long calculatedCrc = CRCCalculator.calculateCRC32(decodedData);
//
//                System.out.printf("解码器接收CRC: 0x%08X\n", receivedCrc);
//                System.out.printf("重新计算CRC: 0x%08X\n", calculatedCrc);
//                System.out.println("CRC一致性: " + (receivedCrc == calculatedCrc ? "✅" : "❌"));
//
//                // 连接ID
//                System.out.println("连接ID: " + result.getConnectionId());
//                System.out.println("时间戳: " + result.getTimestamp());
//
//                System.out.println("\n🎉 结论: 该数据包可以被协议解码器完整解析！");
//
//            } else {
//                System.out.println("❌ 协议解码器解析失败！");
//                System.out.println("可能的原因:");
//                System.out.println("1. 协议格式不正确");
//                System.out.println("2. CRC校验失败");
//                System.out.println("3. 数据损坏");
//                System.out.println("4. 解码器实现有bug");
//            }
//
//        } catch (Exception e) {
//            System.out.println("❌ 解码器测试异常: " + e.getMessage());
//            e.printStackTrace();
//        } finally {
//            channel.close();
//        }
//    }

    /**
     * 执行逆转义操作
     */
    private byte[] performUnescape(byte[] data) {
        java.util.List<Byte> result = new java.util.ArrayList<>();

        for (int i = 0; i < data.length; i++) {
            if (data[i] == (byte)0x5C && i + 1 < data.length) {
                // 遇到转义字符，取下一个字节
                result.add(data[i + 1]);
                i++; // 跳过下一个字节
            } else {
                result.add(data[i]);
            }
        }

        byte[] unescaped = new byte[result.size()];
        for (int i = 0; i < result.size(); i++) {
            unescaped[i] = result.get(i);
        }

        return unescaped;
    }

    /**
     * 简单提取JSON字段值
     */
    private String extractSimpleJsonValue(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*\"([^\"]+)\"";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
        java.util.regex.Matcher m = p.matcher(json);
        if (m.find()) {
            return m.group(1);
        }

        // 尝试数字值
        pattern = "\"" + key + "\"\\s*:\\s*([^,}\\s]+)";
        p = java.util.regex.Pattern.compile(pattern);
        m = p.matcher(json);
        if (m.find()) {
            return m.group(1);
        }

        return "未找到";
    }

    /**
     * 十六进制字符串转字节数组
     */
    private byte[] hexStringToByteArray(String hexString) {
        // 移除所有空格和分隔符
        String cleanHex = hexString.replaceAll("\\s+", "");

        if (cleanHex.length() % 2 != 0) {
            throw new IllegalArgumentException("十六进制字符串长度必须为偶数");
        }

        int length = cleanHex.length();
        byte[] data = new byte[length / 2];

        for (int i = 0; i < length; i += 2) {
            int high = Character.digit(cleanHex.charAt(i), 16);
            int low = Character.digit(cleanHex.charAt(i + 1), 16);

            if (high == -1 || low == -1) {
                throw new IllegalArgumentException("无效的十六进制字符: " +
                        cleanHex.substring(i, i + 2));
            }

            data[i / 2] = (byte) ((high << 4) + low);
        }

        return data;
    }
}