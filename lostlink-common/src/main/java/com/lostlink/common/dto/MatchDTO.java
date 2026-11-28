package com.lostlink.common.dto;

import com.lostlink.common.enums.MatchLevel;
import java.io.Serializable;
import java.time.LocalDateTime;

public record MatchDTO(long id, double score, MatchLevel level,
                       double scoreCategory, double scoreDescription, double scoreLocation,
                       double scoreDate, double scoreFeatures,
                       ReportDTO lostReport, ReportDTO foundReport,
                       LocalDateTime createdAt) implements Serializable {}