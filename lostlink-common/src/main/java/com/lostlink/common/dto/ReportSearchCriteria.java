package com.lostlink.common.dto;

import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;
import java.io.Serializable;

public record ReportSearchCriteria(String keyword, ReportType type, Integer categoryId,
                                   Integer locationId, ReportStatus status) implements Serializable {}