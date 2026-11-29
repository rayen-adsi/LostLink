package com.lostlink.server.rmi;

import com.lostlink.common.dto.MatchDTO;
import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.exception.LostLinkException;
import com.lostlink.common.rmi.MatchService;
import com.lostlink.server.dao.MatchDAO;
import com.lostlink.server.dao.ReportDAO;
import com.lostlink.server.security.SessionManager;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MatchServiceImpl extends UnicastRemoteObject implements MatchService {

    private final MatchDAO matchDAO;
    private final ReportDAO reportDAO;
    private final SessionManager sessions;

    public MatchServiceImpl(MatchDAO matchDAO, ReportDAO reportDAO,
                            SessionManager sessions) throws RemoteException {
        super();
        this.matchDAO = matchDAO;
        this.reportDAO = reportDAO;
        this.sessions = sessions;
    }

    @Override
    public List<MatchDTO> getMyMatches(String token) throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            List<MatchDTO> result = new ArrayList<>();
            for (MatchDAO.Row row : matchDAO.findRowsByUser(userId)) {
                result.add(toDTO(row, userId));
            }
            return result;
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public MatchDTO getMatch(String token, long matchId) throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            MatchDAO.Row row = matchDAO.findRowById(matchId)
                    .orElseThrow(() -> new LostLinkException("Correspondance introuvable."));
            // Only the two people concerned can open a match
            if (row.lostOwnerId() != userId && row.foundOwnerId() != userId) {
                throw new LostLinkException("Vous n'avez pas accès à cette correspondance.");
            }
            return toDTO(row, userId);
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    /** viewerId decides who sees the private details: only the owner of each report. */
    private MatchDTO toDTO(MatchDAO.Row row, long viewerId) throws SQLException, LostLinkException {
        ReportDTO lost = reportDAO.findById(row.lostReportId(), viewerId)
                .orElseThrow(() -> new LostLinkException("Déclaration introuvable."));
        ReportDTO found = reportDAO.findById(row.foundReportId(), viewerId)
                .orElseThrow(() -> new LostLinkException("Déclaration introuvable."));
        return new MatchDTO(row.id(), row.score(), row.level(),
                row.scoreCategory(), row.scoreDescription(), row.scoreLocation(),
                row.scoreDate(), row.scoreFeatures(), lost, found, row.createdAt());
    }

    private static LostLinkException internal(SQLException e) {
        e.printStackTrace();
        return new LostLinkException("Erreur interne du serveur.");
    }
}