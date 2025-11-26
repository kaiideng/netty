/*
 * Copyright 2024 The Netty Project
 *
 * The Netty Project licenses this file to you under the Apache License,
 * version 2.0 (the "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at:
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 */
package io.netty.handler.codec.deviceconsole;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.WebSocketFrame;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.HandshakeComplete;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket handler for the Device Console, responsible for managing connections
 * from Netty nodes and handling command interaction streams.
 */
public class DeviceConsoleWebSocketHandler extends SimpleChannelInboundHandler<WebSocketFrame> {

    // Store all connected nodes (channel -> nodeId)
    private static final ConcurrentHashMap<Channel, String> connectedNodes = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Channel> nodeChannels = new ConcurrentHashMap<>();

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof HandshakeComplete) {
            HandshakeComplete handshake = (HandshakeComplete) evt;
            String nodeId = handshake.requestHeaders().get("X-Node-Id");
            if (nodeId != null) {
                connectedNodes.put(ctx.channel(), nodeId);
                nodeChannels.put(nodeId, ctx.channel());
                System.out.println("Node " + nodeId + " connected to Device Console");
            }
        }
        super.userEventTriggered(ctx, evt);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, WebSocketFrame frame) throws Exception {
        if (frame instanceof TextWebSocketFrame) {
            TextWebSocketFrame textFrame = (TextWebSocketFrame) frame;
            String message = textFrame.text();
            String nodeId = connectedNodes.get(ctx.channel());
            
            if (nodeId != null) {
                System.out.println("Received command from node " + nodeId + ": " + message);
                // Process the command and handle cross-protocol format conflicts
                DeviceConsoleCommandHandler.processCommand(nodeId, message);
            }
        } else {
            // Ignore other frame types
            String message = String.format("%s frame types not supported", frame.getClass().getName());
            ctx.channel().writeAndFlush(new TextWebSocketFrame(message));
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        String nodeId = connectedNodes.remove(ctx.channel());
        if (nodeId != null) {
            nodeChannels.remove(nodeId);
            System.out.println("Node " + nodeId + " disconnected from Device Console");
        }
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        cause.printStackTrace();
        ctx.close();
    }

    // Broadcast a message to all connected nodes
    public static void broadcastMessage(String message) {
        for (Channel channel : connectedNodes.keySet()) {
            if (channel.isActive()) {
                channel.writeAndFlush(new TextWebSocketFrame(message));
            }
        }
    }

    // Send a message to a specific node
    public static void sendToNode(String nodeId, String message) {
        Channel channel = nodeChannels.get(nodeId);
        if (channel != null && channel.isActive()) {
            channel.writeAndFlush(new TextWebSocketFrame(message));
        }
    }
}