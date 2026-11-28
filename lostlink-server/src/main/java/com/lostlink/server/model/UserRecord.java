package com.lostlink.server.model;

import com.lostlink.common.dto.UserDTO;
import com.lostlink.common.enums.UserType;

import java.time.LocalDateTime;

public record UserRecord(long id, String fullName, String email, String passwordHash,
                         String phone, UserType userType, LocalDateTime createdAt) {

    public UserDTO toDTO() {
        return new UserDTO(id, fullName, email, phone, userType, createdAt);
    }
}