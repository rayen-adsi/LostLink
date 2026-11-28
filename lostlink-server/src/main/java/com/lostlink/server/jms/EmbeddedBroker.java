package com.lostlink.server.jms;

import org.apache.activemq.broker.BrokerService;

public class EmbeddedBroker {

    private BrokerService broker;

    public void start() throws Exception {
        broker = new BrokerService();
        broker.setBrokerName("lostlink-broker");
        broker.setPersistent(false);
        broker.setUseJmx(false);
        broker.addConnector("tcp://0.0.0.0:61616");
        broker.start();
    }

    public void stop() throws Exception {
        if (broker != null) {
            broker.stop();
        }
    }
}