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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.channel.ChannelHandler.Sharable;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Command handler for the Device Console, responsible for processing commands,
 * resolving cross-protocol format conflicts, and managing command synchronization.
 */
@Sharable
public class DeviceConsoleCommandHandler extends SimpleChannelInboundHandler<DeviceCommand> {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    
    // Store device command history
    private static final ConcurrentLinkedQueue<DeviceCommand> commandHistory = new ConcurrentLinkedQueue<>();
    
    // Store cross-protocol format mappings
    private static final ConcurrentHashMap<String, JsonNode> protocolFormatMappings = new ConcurrentHashMap<>();
    
    static {
        // Initialize with default protocol format mappings
        try {
            // TCP format mapping
            protocolFormatMappings.put("TCP", OBJECT_MAPPER.readTree("{\"deviceId\": 0, \"command\": 1, \"payload\": 2}"));
            // UDP format mapping
            protocolFormatMappings.put("UDP", OBJECT_MAPPER.readTree("{\"deviceId\": \"device\", \"command\": \"cmd\", \"payload\": \"data\"}"));
            // HTTP format mapping
            protocolFormatMappings.put("HTTP", OBJECT_MAPPER.readTree("{\"deviceId\": \"device_id\", \"command\": \"command_type\", \"payload\": \"content\"}"));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, DeviceCommand command) throws Exception {
        // Add to command history
        commandHistory.add(command);
        if (commandHistory.size() > 10000) {
            commandHistory.poll();
        }
        
        // Resolve cross-protocol format conflicts
        resolveProtocolConflict(command);
        
        // Broadcast the command to all connected nodes
        DeviceConsoleWebSocketHandler.broadcastMessage(OBJECT_MAPPER.writeValueAsString(command));
    }

    /**
     * Resolve cross-protocol format conflicts by normalizing command payload.
     */
    private void resolveProtocolConflict(DeviceCommand command) throws Exception {
        JsonNode formatMapping = protocolFormatMappings.get(command.getProtocolType().name());
        if (formatMapping != null) {
            JsonNode payloadNode = OBJECT_MAPPER.readTree(command.getPayload());
            
            // Normalize payload to standard format
            JsonNode standardPayload = OBJECT_MAPPER.createObjectNode()
                    .put("device_id", payloadNode.get(formatMapping.get("deviceId").asText()).asText())
                    .put("command_type", payloadNode.get(formatMapping.get("command").asText()).asText())
                    .put("content", payloadNode.get(formatMapping.get("payload").asText()).asText());
            
            command.setPayload(OBJECT_MAPPER.writeValueAsString(standardPayload));
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        cause.printStackTrace();
        ctx.close();
    }

    /**
     * Process a command from a node.
     */
    public static void processCommand(String nodeId, String message) {
        try {
            // Parse the message to extract protocol type and command
            JsonNode jsonNode = OBJECT_MAPPER.readTree(message);
            
            String protocol = jsonNode.get("protocol").asText();
            String deviceId = jsonNode.get("deviceId").asText();
            String commandType = jsonNode.get("commandType").asText();
            String payload = jsonNode.get("payload").toString();
            
            // Create and process the device command
            DeviceCommand command = new DeviceCommand(
                    nodeId,
                    DeviceCommand.ProtocolType.valueOf(protocol),
                    deviceId,
                    commandType,
                    payload
            );
            
            // Broadcast the command to all connected nodes
            DeviceConsoleWebSocketHandler.broadcastMessage(OBJECT_MAPPER.writeValueAsString(command));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}