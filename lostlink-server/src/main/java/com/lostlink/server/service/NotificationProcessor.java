package com.lostlink.server.service;

import com.lostlink.common.enums.NotificationType;
import com.lostlink.server.dao.MatchDAO;
import com.lostlink.server.dao.NotificationDAO;
import com.lostlink.server.dao.ReportDAO;
import com.lostlink.server.model.ReportInfo;

import java.sql.SQLException;
import java.util.Optional;

/** Called by the JMS consumer when a MATCH_FOUND event arrives. */
public class NotificationProcessor {

    private static final int MAX_MESSAGE = 255; // size of the "message" column

    private final MatchDAO matchDAO;
    private final ReportDAO reportDAO;
    private final NotificationDAO notificationDAO;

    public NotificationProcessor(MatchDAO matchDAO, ReportDAO reportDAO, NotificationDAO notificationDAO) {
        this.matchDAO = matchDAO;
        this.reportDAO = reportDAO;
        this.notificationDAO = notificationDAO;
    }

    public void onMatchFound(long matchId) throws SQLException {
        Optional<MatchDAO.Row> row = matchDAO.findRowById(matchId);
        if (row.isEmpty()) {
            System.out.println("[Notification] Correspondance " + matchId + " introuvable, ignorée.");
            return;
        }
        MatchDAO.Row match = row.get();
        ReportInfo lost = reportDAO.findInfo(match.lostReportId()).orElse(null);
        ReportInfo found = reportDAO.findInfo(match.foundReportId()).orElse(null);
        if (lost == null || found == null) {
            System.out.println("[Notification] Une déclaration a disparu, correspondance ignorée.");
            return;
        }

        long percent = Math.round(match.score());
        int created = 0;
        created += notifyOnce(match.lostOwnerId(), matchId,
                "Un objet trouvé pourrait correspondre à votre déclaration « " + lost.title()
                        + " » (score " + percent + " %).");
        created += notifyOnce(match.foundOwnerId(), matchId,
                "Un objet perdu pourrait correspondre à l'objet que vous avez trouvé « " + found.title()
                        + " » (score " + percent + " %).");

        System.out.println("[Notification] Correspondance " + matchId + " : "
                + created + " notification(s) créée(s).");
    }

    /** Idempotent: if the same event arrives twice, the second one creates nothing. */
    private int notifyOnce(long userId, long matchId, String message) throws SQLException {
        if (notificationDAO.exists(userId, matchId, NotificationType.MATCH_FOUND)) {
            return 0;
        }
        notificationDAO.insert(userId, NotificationType.MATCH_FOUND, truncate(message), matchId);
        return 1;
    }

    private static String truncate(String text) {
        return text.length() <= MAX_MESSAGE ? text : text.substring(0, MAX_MESSAGE - 1) + "…";
    }
}