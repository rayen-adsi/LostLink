package com.lostlink.common.dto;

import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ReportDTO(long id, ReportType type, String title, String description,
                        int categoryId, String categoryName, String color, String brand,
                        int locationId, String locationName, LocalDate eventDate,
                        ReportStatus status, long ownerId, String ownerName,
                        String privateDetails, boolean hasImage,
                        LocalDateTime createdAt) implements Serializable {}