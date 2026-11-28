package com.lostlink.common.dto;

import java.io.Serializable;

public record LocationDTO(int id, String name, String zone) implements Serializable {}