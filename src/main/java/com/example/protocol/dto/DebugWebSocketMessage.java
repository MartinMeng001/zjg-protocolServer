package com.example.protocol.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DebugWebSocketMessage {
    private String type; // "RECEIVED" | "SENT"
    private String direction; // "IN" | "OUT"
    private String connectionId;
    private String remoteAddress;
    private String hexData;
    private String textData;
    private int dataLength;
    private long timestamp;
    private String error;

    public static DebugWebSocketMessage createReceived(String connectionId, String remoteAddress,
                                                       String hexData, String textData, int dataLength) {
        return new DebugWebSocketMessage(
                "RECEIVED", "IN", connectionId, remoteAddress,
                hexData, textData, dataLength, System.currentTimeMillis(), null
        );
    }

    public static DebugWebSocketMessage createSent(String connectionId, String remoteAddress,
                                                   String hexData, String textData, int dataLength) {
        return new DebugWebSocketMessage(
                "SENT", "OUT", connectionId, remoteAddress,
                hexData, textData, dataLength, System.currentTimeMillis(), null
        );
    }

    public static DebugWebSocketMessage createError(String error) {
        return new DebugWebSocketMessage(
                "ERROR", "", "", "", "", "", 0, System.currentTimeMillis(), error
        );
    }
}
