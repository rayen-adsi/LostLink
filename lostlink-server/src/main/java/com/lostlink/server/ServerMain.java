package com.lostlink.server;

import com.lostlink.server.jms.EmbeddedBroker;

import java.util.concurrent.CountDownLatch;

public class ServerMain {

    public static void main(String[] args) throws Exception {
        EmbeddedBroker broker = new EmbeddedBroker();
        broker.start();
        System.out.println("Server OK - ActiveMQ broker started on tcp://localhost:61616");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                broker.stop();
                System.out.println("Broker stopped.");
            } catch (Exception e) {
                e.printStackTrace();
            }
        }));

        new CountDownLatch(1).await(); // keep the server alive
    }
}