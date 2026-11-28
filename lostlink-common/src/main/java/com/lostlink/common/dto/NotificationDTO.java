package com.lostlink.common.dto;

import com.lostlink.common.enums.NotificationType;
import java.io.Serializable;
import java.time.LocalDateTime;

public record NotificationDTO(long id, NotificationType type, String message,
                              Long matchId, boolean read,
                              LocalDateTime createdAt) implements Serializable {}