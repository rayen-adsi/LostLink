package com.lostlink.server.matching;

import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;
import com.lostlink.server.dao.MatchDAO;
import com.lostlink.server.dao.ReportDAO;
import com.lostlink.server.jms.EventPublisher;
import com.lostlink.server.model.ReportInfo;

import java.sql.SQLException;
import java.util.Optional;

public class MatchingEngine {

    private final ReportDAO reportDAO;
    private final MatchDAO matchDAO;
    private final EventPublisher publisher;

    public MatchingEngine(ReportDAO reportDAO, MatchDAO matchDAO, EventPublisher publisher) {
        this.reportDAO = reportDAO;
        this.matchDAO = matchDAO;
        this.publisher = publisher;
    }

    /** Compares one new report with all the reports of the opposite type. */
    public void process(long reportId) throws SQLException {
        Optional<ReportInfo> found = reportDAO.findInfo(reportId);
        if (found.isEmpty()) {
            System.out.println("[Matching] Déclaration " + reportId + " introuvable (supprimée ?), ignorée.");
            return;
        }
        ReportInfo report = found.get();
        if (report.status() == ReportStatus.RETURNED) {
            return;
        }

        int created = 0;
        int compared = 0;
        for (ReportInfo other : reportDAO.findCandidates(report)) {
            ReportInfo lost = report.type() == ReportType.LOST ? report : other;
            ReportInfo foundItem = report.type() == ReportType.LOST ? other : report;

            // Safety: we only ever compare LOST with FOUND
            if (lost.type() != ReportType.LOST || foundItem.type() != ReportType.FOUND) {
                continue;
            }
            compared++;

            MatchScore score = MatchScorer.score(lost, foundItem);
            if (score.level() == null) {
                continue; // score too low
            }

            Optional<Long> matchId = matchDAO.insertIfAbsent(lost.id(), foundItem.id(), score);
            if (matchId.isPresent()) {
                reportDAO.markMatched(lost.id());
                reportDAO.markMatched(foundItem.id());
                publisher.matchFound(matchId.get());
                created++;
                System.out.println("[Matching] Correspondance " + matchId.get() + " : LOST " + lost.id()
                        + " <-> FOUND " + foundItem.id() + " score=" + score.total() + " (" + score.level() + ")");
            }
        }
        System.out.println("[Matching] Déclaration " + reportId + " : " + compared
                + " comparaison(s), " + created + " nouvelle(s) correspondance(s).");
    }
}