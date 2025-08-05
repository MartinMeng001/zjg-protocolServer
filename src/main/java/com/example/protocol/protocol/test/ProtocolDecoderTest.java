package com.example.protocol.protocol.test;

import com.example.protocol.protocol.codec.ProtocolDecoder;
import com.example.protocol.protocol.codec.ProtocolEncoder;
import com.example.protocol.protocol.model.ProtocolConstants;
import com.example.protocol.protocol.model.ProtocolMessage;
import com.example.protocol.protocol.util.ByteUtils;
import com.example.protocol.protocol.util.CRCCalculator;
import com.example.protocol.protocol.util.EscapeProcessor;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.embedded.EmbeddedChannel;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class ProtocolDecoderTest {

//    public static void main(String[] args) {
//        ProtocolDecoderTest test = new ProtocolDecoderTest();
//
//        // 测试用例1: 完整的JSON数据
//        //String jsonData1 = "{\"ID\":\"1234567890\",\"CMD\":\"system\",\"class\":\"updat\"}";
//
//        String jsonData1 = """
//{"lon": "E11802.07112", "D2": 1, "statusC": " 0", "DistNow": 0, "distance": 4569, "VerA": "V2.0A", "spd": "0.00", "C1": 0.1, "C2": 0.1, "C0a": 0, "Ta": 0, "Ms": 2, "CMD": "ststem", "C0": 0.1, "ID": "DB25070001", "VerC": "V2.0C", "V": 23.8, "loc": 1, "lonC": " 0.000000", "mac1": "00", "status": "A", "V0a": 0, "latC": " 0.000000", "lat": "N3650.09468", "C2a": 0, "T1": 25.6, "T2": 25.6, "C1a": 0, "T0a": 0, "channel": "10", "Mode": 0, "CLen": 1, "mac2": "56", "W2": 0, "W0": 0, "W1": 0, "Va": 0, "V0": 22.9, "D1": 1, "D0": 1}""";
//        test.testCompleteDecoding("测试用例1 - 系统查询", jsonData1);
//        // 测试用例2: 设备状态数据
//        String jsonData2 = "{\"W2\": 1, \"D0\": 1, \"W0\": 0, \"W1\": 1, \"D2\": 0, \"V\": 24.0, \"T1\": 25.6, \"T2\": 25.6, \"C2a\": 2, \"D1\": 0, \"T0a\": 0, \"status\": \"A\", \"V0\": 20.0, \"C2\": 0.0, \"channel\": \"10\", \"C0\": 0.1, \"C1\": 0.0, \"V0a\": 0, \"lon\": \"E11802.07060\", \"CMD\": \"system\", \"ID\": \"865357065355578\", \"Va\": 0, \"mac2\": \"26\", \"C1a\": 2, \"lat\": \"N3650.10129\", \"Ta\": 0, \"mac1\": \"01\", \"C0a\": 0}";
//        test.testCompleteDecoding("测试用例2 - 设备状态", jsonData2);
//
//        // 测试用例3: 控制命令
//        String jsonData3 = "{\"ID\":\"865357065355578\",\"CMD\":\"Control\",\"key\":1,\"Flag\":\"A\"}";
//        test.testCompleteDecoding("测试用例3 - 控制命令", jsonData3);
//
//        // 测试用例4: 包含需要转义的字符
//        String jsonData4 = "{\"ID\":\"test\",\"data\":\"" + (char)0x7E + (char)0x7D + (char)0x5C + "\"}";
//        test.testCompleteDecoding("测试用例4 - 转义字符", jsonData4);
//
//        // 测试用例5: 分包传输测试
//        test.testFragmentedDecoding("测试用例5 - 分包传输", jsonData1);
//
//        // 测试用例6: 错误数据测试
//        test.testErrorCases();
//
//        log.info("所有测试完成！");
//    }

    /**
     * 测试完整数据包解析
     */
//    public void testCompleteDecoding(String testName, String jsonData) {
//        log.info("\n========== {} ==========", testName);
//        log.info("原始JSON数据: {}", jsonData);
//
//        try {
//            // 1. 创建协议消息
//            byte[] messageData = jsonData.getBytes(StandardCharsets.UTF_8);
//            ProtocolMessage originalMessage = new ProtocolMessage(messageData);
//
//            // 2. 编码为协议格式
//            byte[] encodedData = encodeMessage(originalMessage);
//            log.info("编码后数据长度: {} 字节", encodedData.length);
//            log.info("编码后数据（十六进制）: {}", ByteUtils.bytesToHex(encodedData));
//
//            // 3. 解码测试
//            ProtocolMessage decodedMessage = decodeMessage(encodedData);
//
//            if (decodedMessage != null) {
//                String decodedJson = new String(decodedMessage.getData(), StandardCharsets.UTF_8);
//                log.info("解码后JSON数据: {}", decodedJson);
//
//                // 4. 验证数据一致性
//                if (jsonData.equals(decodedJson)) {
//                    log.info("✅ {} - 测试通过！数据完整一致", testName);
//                } else {
//                    log.error("❌ {} - 测试失败！数据不一致", testName);
//                    log.error("期望: {}", jsonData);
//                    log.error("实际: {}", decodedJson);
//                }
//            } else {
//                log.error("❌ {} - 测试失败！解码返回null", testName);
//            }
//
//        } catch (Exception e) {
//            log.error("❌ {} - 测试异常: {}", testName, e.getMessage(), e);
//        }
//    }

    /**
     * 测试分包传输解析
     */
//    public void testFragmentedDecoding(String testName, String jsonData) {
//        log.info("\n========== {} ==========", testName);
//
//        try {
//            // 1. 编码完整数据
//            byte[] messageData = jsonData.getBytes(StandardCharsets.UTF_8);
//            ProtocolMessage originalMessage = new ProtocolMessage(messageData);
//            byte[] encodedData = encodeMessage(originalMessage);
//
//            // 2. 分割数据包（模拟网络分包）
//            List<byte[]> fragments = fragmentData(encodedData, 10); // 每包最多10字节
//            log.info("数据包被分割为 {} 个片段", fragments.size());
//
//            // 3. 创建解码器并逐步输入数据
//            EmbeddedChannel channel = new EmbeddedChannel(new ProtocolDecoder());
//
//            for (int i = 0; i < fragments.size(); i++) {
//                byte[] fragment = fragments.get(i);
//                log.info("输入片段 {} ({} 字节): {}", i + 1, fragment.length, ByteUtils.bytesToHex(fragment));
//
//                ByteBuf fragmentBuf = Unpooled.wrappedBuffer(fragment);
//                channel.writeInbound(fragmentBuf);
//            }
//
//            // 4. 检查解码结果
//            ProtocolMessage decodedMessage = channel.readInbound();
//            if (decodedMessage != null) {
//                String decodedJson = new String(decodedMessage.getData(), StandardCharsets.UTF_8);
//                log.info("分包解码结果: {}", decodedJson);
//
//                if (jsonData.equals(decodedJson)) {
//                    log.info("✅ {} - 分包测试通过！", testName);
//                } else {
//                    log.error("❌ {} - 分包测试失败！数据不一致", testName);
//                }
//            } else {
//                log.error("❌ {} - 分包测试失败！未能解码出完整消息", testName);
//            }
//
//            channel.close();
//
//        } catch (Exception e) {
//            log.error("❌ {} - 分包测试异常: {}", testName, e.getMessage(), e);
//        }
//    }

    /**
     * 测试错误情况
     */
//    public void testErrorCases() {
//        log.info("\n========== 错误测试用例 ==========");
//
//        // 测试1: 无效的开始字节
//        testInvalidData("错误测试1 - 无效开始字节", new byte[]{0x7F, 0x00, 0x05, 0x48, 0x65, 0x6C, 0x6C, 0x6F, 0x7D});
//
//        // 测试2: 无效的结束字节
//        testInvalidData("错误测试2 - 无效结束字节", new byte[]{0x7E, 0x00, 0x05, 0x48, 0x65, 0x6C, 0x6C, 0x6F, 0x7F});
//
//        // 测试3: CRC校验失败（故意修改数据）
//        String jsonData = "{\"ID\":\"test\",\"CMD\":\"system\"}";
//        byte[] validData = encodeMessage(new ProtocolMessage(jsonData.getBytes(StandardCharsets.UTF_8)));
//        // 修改数据部分的一个字节
//        if (validData.length > 10) {
//            validData[10] = (byte)(validData[10] ^ 0xFF);
//        }
//        testInvalidData("错误测试3 - CRC校验失败", validData);
//
//        // 测试4: 长度字段错误
//        testInvalidData("错误测试4 - 长度字段过大", new byte[]{0x7E, (byte)0xFF, (byte)0xFF, 0x48, 0x65, 0x7D});
//    }

    /**
     * 测试无效数据
     */
//    private void testInvalidData(String testName, byte[] invalidData) {
//        log.info("执行 {}", testName);
//        log.info("无效数据: {}", ByteUtils.bytesToHex(invalidData));
//
//        try {
//            ProtocolMessage result = decodeMessage(invalidData);
//            if (result == null) {
//                log.info("✅ {} - 正确拒绝了无效数据", testName);
//            } else {
//                log.warn("⚠️ {} - 意外解析了无效数据: {}", testName, new String(result.getData(), StandardCharsets.UTF_8));
//            }
//        } catch (Exception e) {
//            log.info("✅ {} - 正确抛出异常: {}", testName, e.getMessage());
//        }
//    }

    /**
     * 编码消息为协议格式
     */
    private byte[] encodeMessage(ProtocolMessage message) {
        byte[] data = message.getData();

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
        byte[] result = new byte[1 + 2 + escapedPayload.length + 1];
        int index = 0;

        // 开始字节
        result[index++] = ProtocolConstants.START_BYTE;

        // 长度字段（转义前的长度）
        byte[] lengthBytes = ByteUtils.shortToBytes(payload.length, true);
        result[index++] = lengthBytes[0];
        result[index++] = lengthBytes[1];

        // 转义后的数据
        System.arraycopy(escapedPayload, 0, result, index, escapedPayload.length);
        index += escapedPayload.length;

        // 结束字节
        result[index] = ProtocolConstants.END_BYTE;

        return result;
    }

    /**
     * 解码协议数据
     */
//    private ProtocolMessage decodeMessage(byte[] data) {
//        EmbeddedChannel channel = new EmbeddedChannel(new ProtocolDecoder());
//
//        try {
//            ByteBuf buffer = Unpooled.wrappedBuffer(data);
//            channel.writeInbound(buffer);
//
//            ProtocolMessage message = channel.readInbound();
//            return message;
//        } finally {
//            channel.close();
//        }
//    }

    /**
     * 将数据分割为片段（模拟网络分包）
     */
    private List<byte[]> fragmentData(byte[] data, int maxFragmentSize) {
        List<byte[]> fragments = new ArrayList<>();

        for (int i = 0; i < data.length; i += maxFragmentSize) {
            int fragmentSize = Math.min(maxFragmentSize, data.length - i);
            byte[] fragment = new byte[fragmentSize];
            System.arraycopy(data, i, fragment, 0, fragmentSize);
            fragments.add(fragment);
        }

        return fragments;
    }
}