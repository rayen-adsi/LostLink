package com.lostlink.server.rmi;

import com.lostlink.common.dto.NotificationDTO;
import com.lostlink.common.exception.LostLinkException;
import com.lostlink.common.rmi.NotificationService;
import com.lostlink.server.dao.NotificationDAO;
import com.lostlink.server.security.SessionManager;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.SQLException;
import java.util.List;

public class NotificationServiceImpl extends UnicastRemoteObject implements NotificationService {

    private final NotificationDAO notificationDAO;
    private final SessionManager sessions;

    public NotificationServiceImpl(NotificationDAO notificationDAO,
                                   SessionManager sessions) throws RemoteException {
        super();
        this.notificationDAO = notificationDAO;
        this.sessions = sessions;
    }

    @Override
    public List<NotificationDTO> getMyNotifications(String token) throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            return notificationDAO.findByUser(userId);
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public int getUnreadCount(String token) throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            return notificationDAO.countUnread(userId);
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public void markAsRead(String token, long notificationId) throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            notificationDAO.markRead(notificationId, userId);
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    @Override
    public void markAllAsRead(String token) throws RemoteException, LostLinkException {
        long userId = sessions.requireUserId(token);
        try {
            notificationDAO.markAllRead(userId);
        } catch (SQLException e) {
            throw internal(e);
        }
    }

    private static LostLinkException internal(SQLException e) {
        e.printStackTrace();
        return new LostLinkException("Erreur interne du serveur.");
    }
}