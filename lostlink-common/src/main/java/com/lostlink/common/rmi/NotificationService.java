package com.lostlink.common.rmi;

import com.lostlink.common.dto.NotificationDTO;
import com.lostlink.common.exception.LostLinkException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface NotificationService extends Remote {

    List<NotificationDTO> getMyNotifications(String token)
            throws RemoteException, LostLinkException;

    int getUnreadCount(String token) throws RemoteException, LostLinkException;

    void markAsRead(String token, long notificationId) throws RemoteException, LostLinkException;

    void markAllAsRead(String token) throws RemoteException, LostLinkException;
}