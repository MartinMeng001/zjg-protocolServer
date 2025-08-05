package com.example.protocol.server.handler;

import com.example.protocol.protocol.model.ProtocolMessage;
import com.example.protocol.service.MessageService;
import com.example.protocol.service.DebugService;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class ProtocolMessageHandler extends SimpleChannelInboundHandler<ProtocolMessage> {

    private final MessageService messageService;
    private final DebugService debugService;

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, ProtocolMessage msg) throws Exception {
        log.debug("Received message from {}: {} bytes",
                ctx.channel().remoteAddress(), msg.getData().length);

        try {
            // 通知调试服务处理接收到的数据
            String connectionId = ctx.channel().id().asShortText();
            String remoteAddress = ctx.channel().remoteAddress().toString();
            debugService.handleReceivedData(connectionId, remoteAddress, msg.getData());

            // 处理消息
            messageService.handleMessage(msg, ctx);
        } catch (Exception e) {
            log.error("Error handling message", e);
        }
    }
}