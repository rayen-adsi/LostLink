package com.lostlink.server.service;

import com.lostlink.common.enums.NotificationType;
import com.lostlink.server.dao.MatchDAO;
import com.lostlink.server.dao.NotificationDAO;
import com.lostlink.server.dao.ReportDAO;
import com.lostlink.server.model.ReportInfo;
import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;
import java.util.List;

import java.sql.SQLException;
import java.util.Optional;

/** Called by the JMS consumers when MATCH_FOUND and ITEM_RETURNED events arrive. */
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

    // ---------- MATCH_FOUND ----------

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
        created += notifyOnce(match.lostOwnerId(), matchId, NotificationType.MATCH_FOUND,
                "Un objet trouvé pourrait correspondre à votre déclaration « " + lost.title()
                        + " » (score " + percent + " %).");
        created += notifyOnce(match.foundOwnerId(), matchId, NotificationType.MATCH_FOUND,
                "Un objet perdu pourrait correspondre à l'objet que vous avez trouvé « " + found.title()
                        + " » (score " + percent + " %).");

        System.out.println("[Notification] Correspondance " + matchId + " : "
                + created + " notification(s) créée(s).");
    }

    // ---------- ITEM_RETURNED ----------

    /** The owner of every LOST report that matched this FOUND report is told that the item was returned. */
    /** A report was closed: the owners of the reports it matched with are told. */
    public void onItemReturned(long reportId) throws SQLException {
        ReportInfo closed = reportDAO.findInfo(reportId).orElse(null);
        if (closed == null) {
            System.out.println("[Notification] Déclaration " + reportId + " introuvable, ignorée.");
            return;
        }

        boolean finderClosed = closed.type() == ReportType.FOUND;
        List<MatchDAO.Row> matches = finderClosed
                ? matchDAO.findRowsByFoundReport(reportId)
                : matchDAO.findRowsByLostReport(reportId);

        int created = 0;
        for (MatchDAO.Row match : matches) {
            long recipientId = finderClosed ? match.lostOwnerId() : match.foundOwnerId();
            long otherReportId = finderClosed ? match.lostReportId() : match.foundReportId();
            ReportInfo other = reportDAO.findInfo(otherReportId).orElse(null);
            if (other == null || other.status() == ReportStatus.RETURNED) {
                continue; // nothing left to do for this person
            }

            String message = finderClosed
                    ? "L'objet trouvé « " + closed.title() + " », qui correspondait à votre déclaration « "
                    + other.title() + " », a été marqué comme restitué. "
                    + "Si vous l'avez récupéré, confirmez-le depuis la correspondance."
                    : "Le propriétaire de l'objet perdu « " + closed.title() + " » indique avoir récupéré "
                    + "son objet. Si vous le lui avez remis, vous pouvez clôturer votre déclaration « "
                    + other.title() + " ».";
            created += notifyOnce(recipientId, match.id(), NotificationType.ITEM_RETURNED, message);
        }
        System.out.println("[Notification] Clôture de la déclaration " + reportId + " : "
                + created + " notification(s) créée(s).");
    }

    // ---------- helpers ----------

    /** Idempotent: if the same event arrives twice, the second one creates nothing. */
    private int notifyOnce(long userId, long matchId, NotificationType type, String message)
            throws SQLException {
        if (notificationDAO.exists(userId, matchId, type)) {
            return 0;
        }
        notificationDAO.insert(userId, type, truncate(message), matchId);
        return 1;
    }

    private static String truncate(String text) {
        return text.length() <= MAX_MESSAGE ? text : text.substring(0, MAX_MESSAGE - 1) + "…";
    }
}