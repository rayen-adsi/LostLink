package com.lostlink.client.service;

import com.lostlink.client.config.ClientConfig;
import com.lostlink.common.rmi.AuthService;
import com.lostlink.common.rmi.MatchService;
import com.lostlink.common.rmi.NotificationService;
import com.lostlink.common.rmi.ReportService;
import com.lostlink.common.rmi.RmiConstants;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public final class RmiClient {

    private static Registry registry;
    private static AuthService auth;
    private static ReportService reports;
    private static MatchService matches;
    private static NotificationService notifications;

    private RmiClient() {}

    private static Registry registry() throws RemoteException {
        if (registry == null) {
            registry = LocateRegistry.getRegistry(ClientConfig.rmiHost(), ClientConfig.rmiPort());
        }
        return registry;
    }

    public static synchronized AuthService auth() throws RemoteException, NotBoundException {
        if (auth == null) {
            auth = (AuthService) registry().lookup(RmiConstants.AUTH_SERVICE);
        }
        return auth;
    }

    public static synchronized ReportService reports() throws RemoteException, NotBoundException {
        if (reports == null) {
            reports = (ReportService) registry().lookup(RmiConstants.REPORT_SERVICE);
        }
        return reports;
    }

    public static synchronized MatchService matches() throws RemoteException, NotBoundException {
        if (matches == null) {
            matches = (MatchService) registry().lookup(RmiConstants.MATCH_SERVICE);
        }
        return matches;
    }

    public static synchronized NotificationService notifications() throws RemoteException, NotBoundException {
        if (notifications == null) {
            notifications = (NotificationService) registry().lookup(RmiConstants.NOTIFICATION_SERVICE);
        }
        return notifications;
    }

    /** Forget cached stubs (called after a network failure, so the next call reconnects). */
    public static synchronized void reset() {
        registry = null;
        auth = null;
        reports = null;
        matches = null;
        notifications = null;
    }
}