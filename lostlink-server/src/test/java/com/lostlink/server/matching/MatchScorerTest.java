package com.lostlink.server.matching;

import com.lostlink.common.enums.MatchLevel;
import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;
import com.lostlink.server.model.ReportInfo;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MatchScorerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 29);

    private static ReportInfo lost(String title, String description, int category, String color,
                                   String brand, int locationId, String zone, LocalDate date) {
        return new ReportInfo(1, 1, ReportType.LOST, ReportStatus.ACTIVE, title, description,
                category, color, brand, locationId, zone, date);
    }

    private static ReportInfo found(String title, String description, int category, String color,
                                    String brand, int locationId, String zone, LocalDate date) {
        return new ReportInfo(2, 2, ReportType.FOUND, ReportStatus.ACTIVE, title, description,
                category, color, brand, locationId, zone, date);
    }

    @Test
    void similarReportsAreVeryLikely() {
        ReportInfo l = lost("Téléphone Samsung noir", "Samsung Galaxy noir avec coque transparente",
                1, "Noir", "Samsung", 1, "Bibliothèque", TODAY);
        ReportInfo f = found("Téléphone noir trouvé", "Téléphone noir trouvé à la bibliothèque",
                1, "noir", null, 1, "Bibliothèque", TODAY);

        MatchScore score = MatchScorer.score(l, f);

        assertEquals(100, score.category(), 0.01);
        assertEquals(40, score.description(), 0.01);
        assertEquals(100, score.location(), 0.01);
        assertEquals(100, score.date(), 0.01);
        assertEquals(100, score.features(), 0.01);
        assertEquals(85.0, score.total(), 0.01);
        assertEquals(MatchLevel.VERY_LIKELY, score.level());
    }

    @Test
    void unrelatedReportsAreNotSaved() {
        ReportInfo l = lost("Téléphone Samsung noir", "Samsung Galaxy noir avec coque transparente",
                1, "Noir", "Samsung", 1, "Bibliothèque", TODAY);
        ReportInfo f = found("Clés rouges", "Trousseau de clés",
                5, "rouge", null, 9, "Extérieur", TODAY.plusDays(10));

        MatchScore score = MatchScorer.score(l, f);

        assertEquals(0, score.total(), 0.01);
        assertNull(score.level());
    }

    @Test
    void mediumScoreIsPossible() {
        // same category, same place, same day, nothing to compare for color/brand, different words
        ReportInfo l = lost("Sac bleu", "Sac à dos", 4, null, null, 1, "Bibliothèque", TODAY);
        ReportInfo f = found("Parapluie", "Parapluie noir", 4, null, null, 1, "Bibliothèque", TODAY);

        MatchScore score = MatchScorer.score(l, f);

        assertEquals(67.5, score.total(), 0.01);
        assertEquals(MatchLevel.POSSIBLE, score.level());
    }

    @Test
    void objectFoundBeforeItWasLostScoresZeroForDate() {
        ReportInfo l = lost("Sac bleu", "Sac à dos", 4, null, null, 1, "Bibliothèque", TODAY);
        ReportInfo f = found("Sac bleu", "Sac à dos", 4, null, null, 1, "Bibliothèque", TODAY.minusDays(2));

        assertEquals(0, MatchScorer.score(l, f).date(), 0.01);
    }

    @Test
    void dateScoreDropsTenPointsPerDay() {
        ReportInfo l = lost("Sac bleu", "Sac à dos", 4, null, null, 1, "Bibliothèque", TODAY);
        ReportInfo f = found("Sac bleu", "Sac à dos", 4, null, null, 1, "Bibliothèque", TODAY.plusDays(3));

        assertEquals(70, MatchScorer.score(l, f).date(), 0.01);
    }

    @Test
    void sameZoneButDifferentPlaceScoresSeventy() {
        ReportInfo l = lost("Sac bleu", "Sac à dos", 4, null, null, 1, "Amphithéâtres", TODAY);
        ReportInfo f = found("Sac bleu", "Sac à dos", 4, null, null, 2, "Amphithéâtres", TODAY);

        assertEquals(70, MatchScorer.score(l, f).location(), 0.01);
    }

    @Test
    void missingColorAndBrandGiveNeutralScore() {
        ReportInfo l = lost("Sac bleu", "Sac à dos", 4, null, null, 1, "Bibliothèque", TODAY);
        ReportInfo f = found("Sac bleu", "Sac à dos", 4, "", "  ", 1, "Bibliothèque", TODAY);

        assertEquals(50, MatchScorer.score(l, f).features(), 0.01);
    }
}