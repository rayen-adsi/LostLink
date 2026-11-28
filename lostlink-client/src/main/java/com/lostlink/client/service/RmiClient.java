package com.lostlink.client.service;

import com.lostlink.client.config.ClientConfig;
import com.lostlink.common.rmi.AuthService;
import com.lostlink.common.rmi.RmiConstants;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public final class RmiClient {

    private static AuthService auth;

    private RmiClient() {}

    public static synchronized AuthService auth() throws RemoteException, NotBoundException {
        if (auth == null) {
            Registry registry = LocateRegistry.getRegistry(ClientConfig.rmiHost(), ClientConfig.rmiPort());
            auth = (AuthService) registry.lookup(RmiConstants.AUTH_SERVICE);
        }
        return auth;
    }

    /** Forget cached stubs (called after a network failure, so the next call reconnects). */
    public static synchronized void reset() {
        auth = null;
    }
}