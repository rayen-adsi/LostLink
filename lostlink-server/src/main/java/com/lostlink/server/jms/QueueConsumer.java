package com.lostlink.server.jms;

import com.lostlink.server.config.AppConfig;
import org.apache.activemq.ActiveMQConnectionFactory;

import javax.jms.Connection;
import javax.jms.JMSException;
import javax.jms.MapMessage;
import javax.jms.MessageConsumer;
import javax.jms.Session;

/** Listens to one queue and gives each message to a handler, on a thread managed by JMS. */
public class QueueConsumer implements AutoCloseable {

    @FunctionalInterface
    public interface Handler {
        void handle(MapMessage message) throws Exception;
    }

    private final String name;
    private final String queueName;
    private final Handler handler;
    private Connection connection;

    public QueueConsumer(String name, String queueName, Handler handler) {
        this.name = name;
        this.queueName = queueName;
        this.handler = handler;
    }

    public void start() throws JMSException {
        connection = new ActiveMQConnectionFactory(AppConfig.get("jms.broker.url")).createConnection();
        Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
        MessageConsumer consumer = session.createConsumer(session.createQueue(queueName));

        consumer.setMessageListener(message -> {
            try {
                handler.handle((MapMessage) message);
            } catch (Exception e) {
                System.err.println("[" + name + "] Erreur de traitement, le message sera livré à nouveau : " + e);
                throw new RuntimeException(e); // makes ActiveMQ deliver the message again
            }
        });

        connection.start();
        System.out.println("[JMS] " + name + " à l'écoute de la file " + queueName);
    }

    @Override
    public void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (JMSException ignored) {
                // nothing more to do
            }
        }
    }
}