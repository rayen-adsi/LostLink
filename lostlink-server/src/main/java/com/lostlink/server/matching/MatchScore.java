package com.lostlink.server.matching;

import com.lostlink.common.enums.MatchLevel;

/** level is null when the total is too low to keep the match. */
public record MatchScore(double total, double category, double description,
                         double location, double date, double features, MatchLevel level) {}