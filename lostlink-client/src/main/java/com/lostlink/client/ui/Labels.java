package com.lostlink.client.ui;

import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;
import com.lostlink.common.enums.MatchLevel;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import com.lostlink.common.enums.UserType;

public final class Labels {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Labels() {}

    public static String type(ReportType type) {
        return switch (type) {
            case LOST -> "Perdu";
            case FOUND -> "Trouvé";
        };
    }

    public static String status(ReportStatus status) {
        return switch (status) {
            case ACTIVE -> "Actif";
            case MATCHED -> "Correspondance";
            case RETURNED -> "Restitué";
        };
    }

    public static String date(LocalDate date) {
        return date.format(DATE);
    }

    public static String initials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String second = parts.length > 1 ? parts[1].substring(0, 1) : "";
        return (first + second).toUpperCase();
    }
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static String dateTime(LocalDateTime time) {
        return time.format(DATE_TIME);
    }

    public static String level(MatchLevel level) {
        return switch (level) {
            case VERY_LIKELY -> "Très probable";
            case POSSIBLE -> "Possible";
        };
    }
    public static String userType(UserType type) {
        return switch (type) {
            case STUDENT -> "Étudiant";
            case TEACHER -> "Enseignant";
            case STAFF -> "Personnel";
        };
    }
}