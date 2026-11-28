package com.lostlink.common.dto;

import java.io.Serializable;

public record LoginResult(String token, UserDTO user) implements Serializable {}