package com.lostlink.client.service;

import com.lostlink.client.config.ClientConfig;
import com.lostlink.common.chat.ChatProtocol;
import com.lostlink.common.exception.LostLinkException;
import javafx.application.Platform;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ChatClient {

    public record ChatMessage(long id, long matchId, long senderId, LocalDateTime sentAt, String text) {}

    /** All methods are optional. They are always called on the JavaFX thread. */
    public interface Listener {
        default void onMessage(ChatMessage message) {}
        default void onHistoryEnd(long matchId) {}
        default void onError(String message) {}
        default void onDisconnected() {}
    }

    private static final int CONNECT_TIMEOUT_MS = 4000;
    private static final String UNAVAILABLE =
            "Messagerie indisponible. Vérifiez que le serveur de messagerie est démarré.";

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static Socket socket;
    private static PrintWriter writer;
    private static volatile boolean connected;

    private ChatClient() {}

    public static boolean isConnected() {
        return connected;
    }

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    public static void removeListener(Listener listener) {
        LISTENERS.remove(listener);
    }

    // ---------- connection ----------

    /** Opens the connection and authenticates with the session token. Does nothing if already connected. */
    public static synchronized void connect() throws LostLinkException {
        if (connected) {
            return;
        }
        String token = Session.token();
        if (token == null) {
            throw new LostLinkException("Session invalide. Veuillez vous reconnecter.");
        }

        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(ClientConfig.chatHost(), ClientConfig.chatPort()), CONNECT_TIMEOUT_MS);
            s.setSoTimeout(CONNECT_TIMEOUT_MS); // do not wait forever for the answer to AUTH
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);

            out.println(ChatProtocol.AUTH + " " + token);
            String reply = in.readLine();
            if (reply == null || !reply.startsWith(ChatProtocol.OK)) {
                closeSocket(s);
                String reason = reply != null && reply.startsWith(ChatProtocol.ERR + " ")
                        ? reply.substring(ChatProtocol.ERR.length() + 1)
                        : "Authentification refusée par la messagerie.";
                throw new LostLinkException(reason);
            }

            s.setSoTimeout(0);
            socket = s;
            writer = out;
            connected = true;

            Thread reader = new Thread(() -> readLoop(s, in), "chat-reader");
            reader.setDaemon(true);
            reader.start();
        } catch (IOException e) {
            closeSocket(s);
            throw new LostLinkException(UNAVAILABLE);
        }
    }

    /** Called when the user logs out. */
    public static synchronized void disconnect() {
        LISTENERS.clear();
        if (writer != null) {
            writer.println(ChatProtocol.QUIT);
        }
        closeConnection();
    }

    private static void closeConnection() {
        connected = false;
        closeSocket(socket);
        socket = null;
        writer = null;
    }

    private static void closeSocket(Socket s) {
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
                // nothing more to do
            }
        }
    }

    // ---------- sending ----------

    public static void requestHistory(long matchId) throws LostLinkException {
        sendLine(ChatProtocol.HISTORY + " " + matchId);
    }

    public static void send(long matchId, String text) throws LostLinkException {
        String oneLine = text.replaceAll("[\\r\\n]+", " ").strip();
        sendLine(ChatProtocol.SEND + " " + matchId + " " + oneLine);
    }

    private static synchronized void sendLine(String line) throws LostLinkException {
        if (!connected || writer == null) {
            throw new LostLinkException(UNAVAILABLE);
        }
        writer.println(line);
        if (writer.checkError()) {
            closeConnection();
            throw new LostLinkException("Connexion à la messagerie perdue.");
        }
    }

    // ---------- receiving (runs on the chat-reader thread) ----------

    private static void readLoop(Socket s, BufferedReader in) {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                handle(line);
            }
        } catch (IOException ignored) {
            // connection lost
        } finally {
            markDisconnected(s);
        }
    }

    private static synchronized void markDisconnected(Socket s) {
        if (socket == s) {
            closeConnection();
            Platform.runLater(() -> {
                for (Listener l : LISTENERS) {
                    l.onDisconnected();
                }
            });
        }
    }

    private static void handle(String line) {
        if (line.startsWith(ChatProtocol.MSG + " ")) {
            // MSG <id> <matchId> <senderId> <time> <text>
            String[] p = line.split(" ", 6);
            if (p.length < 6) {
                return;
            }
            try {
                ChatMessage message = new ChatMessage(
                        Long.parseLong(p[1]), Long.parseLong(p[2]), Long.parseLong(p[3]),
                        ChatProtocol.parseTime(p[4]), p[5]);
                Platform.runLater(() -> {
                    for (Listener l : LISTENERS) {
                        l.onMessage(message);
                    }
                });
            } catch (NumberFormatException | DateTimeParseException e) {
                // ignore a malformed line
            }
        } else if (line.startsWith(ChatProtocol.HISTORY_END + " ")) {
            try {
                long matchId = Long.parseLong(line.substring(ChatProtocol.HISTORY_END.length() + 1).trim());
                Platform.runLater(() -> {
                    for (Listener l : LISTENERS) {
                        l.onHistoryEnd(matchId);
                    }
                });
            } catch (NumberFormatException e) {
                // ignore a malformed line
            }
        } else if (line.startsWith(ChatProtocol.ERR + " ")) {
            String reason = line.substring(ChatProtocol.ERR.length() + 1);
            Platform.runLater(() -> {
                for (Listener l : LISTENERS) {
                    l.onError(reason);
                }
            });
        }
    }
}