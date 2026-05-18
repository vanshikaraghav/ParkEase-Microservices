package com.parkease.notification.dto;

import lombok.Data;

@Data
public class BroadcastRequest {
    private String subject;
    private String message;
    private String targetRole; // e.g. "ALL", "DRIVER", "LOT_MANAGER"
}
