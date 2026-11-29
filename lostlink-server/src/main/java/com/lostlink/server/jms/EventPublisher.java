package com.lostlink.server.jms;

import com.lostlink.common.event.EventType;
import com.lostlink.common.event.JmsDestinations;
import com.lostlink.server.config.AppConfig;
import org.apache.activemq.ActiveMQConnectionFactory;

import javax.jms.Connection;
import javax.jms.DeliveryMode;
import javax.jms.JMSException;
import javax.jms.MapMessage;
import javax.jms.MessageProducer;
import javax.jms.Session;

public class EventPublisher implements AutoCloseable {

    private final Connection connection;

    public EventPublisher() throws JMSException {
        ActiveMQConnectionFactory factory = new ActiveMQConnectionFactory(AppConfig.get("jms.broker.url"));
        connection = factory.createConnection();
        connection.start();
    }

    public void reportCreated(long reportId) {
        send(EventType.REPORT_CREATED, JmsDestinations.REPORT_CREATED, JmsDestinations.KEY_REPORT_ID, reportId);
    }

    public void matchFound(long matchId) {
        send(EventType.MATCH_FOUND, JmsDestinations.MATCH_FOUND, JmsDestinations.KEY_MATCH_ID, matchId);
    }

    public void itemReturned(long reportId) {
        send(EventType.ITEM_RETURNED, JmsDestinations.ITEM_RETURNED, JmsDestinations.KEY_REPORT_ID, reportId);
    }

    private void send(EventType type, String queueName, String key, long value) {
        Session session = null;
        try {
            session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
            MessageProducer producer = session.createProducer(session.createQueue(queueName));
            producer.setDeliveryMode(DeliveryMode.PERSISTENT);

            MapMessage message = session.createMapMessage();
            message.setString(JmsDestinations.KEY_EVENT_TYPE, type.name());
            message.setLong(key, value);
            producer.send(message);

            System.out.println("[JMS] " + type + " publié (" + key + "=" + value + ")");
        } catch (JMSException e) {
            // The business operation already succeeded: we log the problem but do not fail the user's request.
            System.err.println("[JMS] Échec de publication de " + type + " : " + e.getMessage());
        } finally {
            if (session != null) {
                try {
                    session.close();
                } catch (JMSException ignored) {
                    // nothing more to do
                }
            }
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (JMSException ignored) {
            // nothing more to do
        }
    }
}