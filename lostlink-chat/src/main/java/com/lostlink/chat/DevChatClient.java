package com.lostlink.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class DevChatClient {

    public static void main(String[] args) throws Exception {
        Socket socket = new Socket("localhost", 5555);

        Thread reader = new Thread(() -> {
            try {
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                String line;
                while ((line = in.readLine()) != null) {
                    System.out.println("<< " + line);
                }
            } catch (IOException ignored) {
                // closed
            }
            System.out.println("== Connexion fermée ==");
        });
        reader.setDaemon(true);
        reader.start();

        PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        BufferedReader console = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line;
        while ((line = console.readLine()) != null) {
            out.println(line);
            if (line.equalsIgnoreCase("QUIT")) {
                break;
            }
        }
        socket.close();
    }
}