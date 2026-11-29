package com.lostlink.server.model;

import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;

import java.time.LocalDate;

public record ReportInfo(long id, long userId, ReportType type, ReportStatus status,
                         String title, String description, int categoryId,
                         String color, String brand, int locationId, String zone,
                         LocalDate eventDate) {}