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

/**
 * Represents a device command with protocol information and payload.
 */
public class DeviceCommand {

    public enum ProtocolType {
        TCP, UDP, HTTP
    }

    private String nodeId;
    private ProtocolType protocolType;
    private String deviceId;
    private String commandType;
    private String payload;
    private long timestamp;

    public DeviceCommand(String nodeId, ProtocolType protocolType, String deviceId, String commandType, String payload) {
        this.nodeId = nodeId;
        this.protocolType = protocolType;
        this.deviceId = deviceId;
        this.commandType = commandType;
        this.payload = payload;
        this.timestamp = System.currentTimeMillis();
    }

    // Getters and Setters
    public String getNodeId() { return nodeId; }
    public void setNodeId(String nodeId) { this.nodeId = nodeId; }
    
    public ProtocolType getProtocolType() { return protocolType; }
    public void setProtocolType(ProtocolType protocolType) { this.protocolType = protocolType; }
    
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    
    public String getCommandType() { return commandType; }
    public void setCommandType(String commandType) { this.commandType = commandType; }
    
    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
    
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    
    @Override
    public String toString() {
        return String.format("DeviceCommand{nodeId='%s', protocolType=%s, deviceId='%s', commandType='%s', payload='%s', timestamp=%d}",
                nodeId, protocolType, deviceId, commandType, payload, timestamp);
    }
}