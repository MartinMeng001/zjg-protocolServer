package com.example.protocol.protocol.codec;

import com.example.protocol.protocol.model.ProtocolConstants;
import com.example.protocol.protocol.model.ProtocolMessage;
import com.example.protocol.protocol.util.ByteUtils;
import com.example.protocol.protocol.util.CRCCalculator;
import com.example.protocol.protocol.util.EscapeProcessor;
import com.example.protocol.service.DebugService;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

@Slf4j
public class ProtocolEncoder extends MessageToByteEncoder<ProtocolMessage> {

    private DebugService debugService;

    @Override
    public void handlerAdded(ChannelHandlerContext ctx) throws Exception {
        super.handlerAdded(ctx);
        // 通过应用上下文获取DebugService（因为这是通过new创建的，不是Spring管理的Bean）
        ApplicationContext applicationContext =
                (ApplicationContext) ctx.channel().attr(io.netty.util.AttributeKey.valueOf("applicationContext")).get();
        if (applicationContext != null) {
            debugService = applicationContext.getBean(DebugService.class);
        }
    }

    @Override
    protected void encode(ChannelHandlerContext ctx, ProtocolMessage msg, ByteBuf out) throws Exception {
        byte[] data = msg.getData();

        // 计算CRC
        long crc = CRCCalculator.calculateCRC32(data);
        byte[] crcBytes = ByteUtils.intToBytes((int)crc, true);

        // 组合数据和CRC
        byte[] payload = new byte[data.length + crcBytes.length];
        System.arraycopy(data, 0, payload, 0, data.length);
        System.arraycopy(crcBytes, 0, payload, data.length, crcBytes.length);

        // 转义处理
        byte[] escapedPayload = EscapeProcessor.escape(payload);

        // 记录编码前的位置
        int startIndex = out.writerIndex();

        // 构建完整报文
        out.writeByte(ProtocolConstants.START_BYTE);

        // 写入长度字段（转义前的长度）
        byte[] lengthBytes = ByteUtils.shortToBytes(payload.length, true);
        out.writeBytes(lengthBytes);

        // 写入转义后的数据
        out.writeBytes(escapedPayload);

        // 写入结束字节
        out.writeByte(ProtocolConstants.END_BYTE);

        // 获取编码后的完整数据
        int endIndex = out.writerIndex();
        int encodedLength = endIndex - startIndex;

        // 通知调试服务处理发送的数据
        if (debugService != null) {
            byte[] encodedData = new byte[encodedLength];
            out.getBytes(startIndex, encodedData);

            String connectionId = ctx.channel().id().asShortText();
            String remoteAddress = ctx.channel().remoteAddress().toString();
            debugService.handleSentProtocolMessage(connectionId, remoteAddress, msg, encodedData);
        }

        log.debug("Encoded message: {} bytes -> {} bytes", data.length, encodedLength);
    }
}