package com.lostlink.server.matching;

import com.lostlink.common.enums.MatchLevel;
import com.lostlink.server.model.ReportInfo;

import java.text.Normalizer;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class MatchScorer {

    // ----- weights (their sum must be 1.00) -----
    private static final double W_CATEGORY = 0.20;
    private static final double W_DESCRIPTION = 0.25;
    private static final double W_LOCATION = 0.25;
    private static final double W_DATE = 0.15;
    private static final double W_FEATURES = 0.15;

    // ----- thresholds -----
    private static final double VERY_LIKELY_MIN = 80;
    private static final double POSSIBLE_MIN = 60;

    private static final String OTHER_ZONE = "Autre";
    private static final double UNKNOWN_FEATURES = 50;

    private static final Set<String> STOP_WORDS = Set.of(
            "les", "des", "une", "est", "avec", "dans", "pour", "sur", "par", "que", "qui",
            "mon", "mes", "son", "ses", "cette", "ces", "aux", "the", "and", "with");

    private MatchScorer() {}

    public static MatchScore score(ReportInfo lost, ReportInfo found) {
        double category = lost.categoryId() == found.categoryId() ? 100 : 0;
        double description = descriptionScore(lost, found);
        double location = locationScore(lost, found);
        double date = dateScore(lost, found);
        double features = featuresScore(lost, found);

        double total = W_CATEGORY * category
                + W_DESCRIPTION * description
                + W_LOCATION * location
                + W_DATE * date
                + W_FEATURES * features;
        total = round2(total);

        MatchLevel level = null; // null = too weak, the match will not be saved
        if (total >= VERY_LIKELY_MIN) {
            level = MatchLevel.VERY_LIKELY;
        } else if (total >= POSSIBLE_MIN) {
            level = MatchLevel.POSSIBLE;
        }
        return new MatchScore(total, round2(category), round2(description),
                round2(location), round2(date), round2(features), level);
    }

    // ---------- the 5 questions ----------

    /** Shared words between the two texts (Dice coefficient), from 0 to 100. */
    private static double descriptionScore(ReportInfo lost, ReportInfo found) {
        Set<String> a = tokens(lost.title() + " " + lost.description());
        Set<String> b = tokens(found.title() + " " + found.description());
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        int shared = 0;
        for (String word : a) {
            if (b.contains(word)) {
                shared++;
            }
        }
        return 100.0 * 2 * shared / (a.size() + b.size());
    }

    /** Same place = 100, same zone = 70, "other place" = 30, otherwise 0. */
    private static double locationScore(ReportInfo lost, ReportInfo found) {
        if (lost.locationId() == found.locationId()) {
            return 100;
        }
        if (OTHER_ZONE.equals(lost.zone()) || OTHER_ZONE.equals(found.zone())) {
            return 30;
        }
        if (lost.zone().equals(found.zone())) {
            return 70;
        }
        return 0;
    }

    /** Same day = 100, minus 10 per day. Found before it was lost is impossible = 0. */
    private static double dateScore(ReportInfo lost, ReportInfo found) {
        long days = ChronoUnit.DAYS.between(lost.eventDate(), found.eventDate());
        if (days < 0) {
            return 0;
        }
        return Math.max(0, 100 - 10.0 * days);
    }

    /** Color and brand, compared only when both reports filled them in. */
    private static double featuresScore(ReportInfo lost, ReportInfo found) {
        List<Double> parts = new ArrayList<>();
        compare(parts, lost.color(), found.color());
        compare(parts, lost.brand(), found.brand());
        if (parts.isEmpty()) {
            return UNKNOWN_FEATURES; // nothing to compare: neither rewarded nor punished
        }
        double sum = 0;
        for (double p : parts) {
            sum += p;
        }
        return sum / parts.size();
    }

    private static void compare(List<Double> parts, String a, String b) {
        if (a == null || a.isBlank() || b == null || b.isBlank()) {
            return;
        }
        String x = normalize(a);
        String y = normalize(b);
        if (x.equals(y)) {
            parts.add(100.0);
        } else if (x.contains(y) || y.contains(x)) {
            parts.add(70.0); // for example "noir" and "noir mat"
        } else {
            parts.add(0.0);
        }
    }

    // ---------- text helpers ----------

    private static String normalize(String text) {
        String lower = text.toLowerCase(Locale.ROOT).trim();
        return Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /** Lowercase words without accents, without small words, without a final plural "s". */
    private static Set<String> tokens(String text) {
        Set<String> result = new HashSet<>();
        for (String word : normalize(text).split("[^a-z0-9]+")) {
            if (word.length() < 3 || STOP_WORDS.contains(word)) {
                continue;
            }
            if (word.length() > 3 && word.endsWith("s")) {
                word = word.substring(0, word.length() - 1);
            }
            result.add(word);
        }
        return result;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}