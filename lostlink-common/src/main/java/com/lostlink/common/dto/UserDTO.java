package com.lostlink.common.dto;

import com.lostlink.common.enums.UserType;
import java.io.Serializable;
import java.time.LocalDateTime;

public record UserDTO(long id, String fullName, String email, String phone,
                      UserType userType, LocalDateTime createdAt) implements Serializable {}