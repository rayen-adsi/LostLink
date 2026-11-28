package com.lostlink.server;

import com.lostlink.common.rmi.RmiConstants;
import com.lostlink.server.config.AppConfig;
import com.lostlink.server.dao.ReferenceDAO;
import com.lostlink.server.dao.ReportDAO;
import com.lostlink.server.dao.SessionDAO;
import com.lostlink.server.dao.UserDAO;
import com.lostlink.server.db.Database;
import com.lostlink.server.jms.EmbeddedBroker;
import com.lostlink.server.rmi.AuthServiceImpl;
import com.lostlink.server.rmi.ReportServiceImpl;
import com.lostlink.server.security.SessionManager;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.concurrent.CountDownLatch;

public class ServerMain {

    private static Registry registry; // static field: keeps the registry alive

    public static void main(String[] args) throws Exception {
        // 1. MySQL
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM locations")) {
            rs.next();
            System.out.println("MySQL OK - lieux en base : " + rs.getInt(1));
        }

        // 2. ActiveMQ
        EmbeddedBroker broker = new EmbeddedBroker();
        broker.start();
        System.out.println("ActiveMQ OK - broker sur " + AppConfig.get("jms.broker.url"));

        // 3. RMI
        System.setProperty("java.rmi.server.hostname", AppConfig.get("rmi.host"));
        registry = LocateRegistry.createRegistry(AppConfig.getInt("rmi.port"));

        UserDAO userDAO = new UserDAO();
        SessionDAO sessionDAO = new SessionDAO();
        ReportDAO reportDAO = new ReportDAO();
        ReferenceDAO referenceDAO = new ReferenceDAO();
        SessionManager sessionManager = new SessionManager(sessionDAO);

        registry.rebind(RmiConstants.AUTH_SERVICE,
                new AuthServiceImpl(userDAO, sessionDAO, sessionManager));
        registry.rebind(RmiConstants.REPORT_SERVICE,
                new ReportServiceImpl(reportDAO, referenceDAO, sessionManager));
        System.out.println("RMI OK - AuthService et ReportService publiés sur le port "
                + AppConfig.getInt("rmi.port"));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                broker.stop();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }));

        new CountDownLatch(1).await();
    }
}