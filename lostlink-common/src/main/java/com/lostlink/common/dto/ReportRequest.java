package com.lostlink.common.dto;

import com.lostlink.common.enums.ReportType;
import java.io.Serializable;
import java.time.LocalDate;

public record ReportRequest(ReportType type, String title, String description,
                            int categoryId, String color, String brand,
                            int locationId, LocalDate eventDate,
                            String privateDetails, byte[] imageData) implements Serializable {}