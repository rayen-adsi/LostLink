package com.lostlink.server;

import com.lostlink.common.event.JmsDestinations;
import com.lostlink.common.rmi.RmiConstants;
import com.lostlink.server.config.AppConfig;
import com.lostlink.server.dao.MatchDAO;
import com.lostlink.server.dao.NotificationDAO;
import com.lostlink.server.dao.ReferenceDAO;
import com.lostlink.server.dao.ReportDAO;
import com.lostlink.server.dao.SessionDAO;
import com.lostlink.server.dao.UserDAO;
import com.lostlink.server.db.Database;
import com.lostlink.server.jms.EmbeddedBroker;
import com.lostlink.server.jms.EventPublisher;
import com.lostlink.server.jms.QueueConsumer;
import com.lostlink.server.matching.MatchingEngine;
import com.lostlink.server.rmi.AuthServiceImpl;
import com.lostlink.server.rmi.MatchServiceImpl;
import com.lostlink.server.rmi.NotificationServiceImpl;
import com.lostlink.server.rmi.ReportServiceImpl;
import com.lostlink.server.security.SessionManager;
import com.lostlink.server.service.NotificationProcessor;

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

        // 2. DAOs
        UserDAO userDAO = new UserDAO();
        SessionDAO sessionDAO = new SessionDAO();
        ReportDAO reportDAO = new ReportDAO();
        ReferenceDAO referenceDAO = new ReferenceDAO();
        MatchDAO matchDAO = new MatchDAO();
        NotificationDAO notificationDAO = new NotificationDAO();
        SessionManager sessionManager = new SessionManager(sessionDAO);

        // 3. ActiveMQ broker, publisher and consumers
        EmbeddedBroker broker = new EmbeddedBroker();
        broker.start();
        System.out.println("ActiveMQ OK - broker sur " + AppConfig.get("jms.broker.url"));

        EventPublisher publisher = new EventPublisher();
        MatchingEngine engine = new MatchingEngine(reportDAO, matchDAO, publisher);
        NotificationProcessor notifications = new NotificationProcessor(matchDAO, reportDAO, notificationDAO);

        QueueConsumer matchingConsumer = new QueueConsumer("MatchingService", JmsDestinations.REPORT_CREATED,
                message -> engine.process(message.getLong(JmsDestinations.KEY_REPORT_ID)));
        matchingConsumer.start();

        QueueConsumer notificationConsumer = new QueueConsumer("NotificationService", JmsDestinations.MATCH_FOUND,
                message -> notifications.onMatchFound(message.getLong(JmsDestinations.KEY_MATCH_ID)));
        notificationConsumer.start();
        QueueConsumer returnConsumer = new QueueConsumer("ReturnService", JmsDestinations.ITEM_RETURNED,
                message -> notifications.onItemReturned(message.getLong(JmsDestinations.KEY_REPORT_ID)));
        returnConsumer.start();

        // 4. RMI
        System.setProperty("java.rmi.server.hostname", AppConfig.get("rmi.host"));
        registry = LocateRegistry.createRegistry(AppConfig.getInt("rmi.port"));

        registry.rebind(RmiConstants.AUTH_SERVICE,
                new AuthServiceImpl(userDAO, sessionDAO, sessionManager));
        registry.rebind(RmiConstants.REPORT_SERVICE,
                new ReportServiceImpl(reportDAO, referenceDAO, sessionManager, publisher));
        registry.rebind(RmiConstants.MATCH_SERVICE,
                new MatchServiceImpl(matchDAO, reportDAO, sessionManager));
        registry.rebind(RmiConstants.NOTIFICATION_SERVICE,
                new NotificationServiceImpl(notificationDAO, sessionManager));
        System.out.println("RMI OK - Auth, Report, Match et Notification publiés sur le port "
                + AppConfig.getInt("rmi.port"));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            matchingConsumer.close();
            notificationConsumer.close();
            returnConsumer.close();
            publisher.close();
            try {
                broker.stop();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }));

        new CountDownLatch(1).await();
    }
}