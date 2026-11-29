package com.lostlink.chat.server;

import com.lostlink.chat.dao.ChatDAO;
import com.lostlink.common.chat.ChatProtocol;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Optional;

class ClientHandler implements Runnable {

    private static final int AUTH_TIMEOUT_MS = 30_000;
    private static final int HISTORY_LIMIT = 200;

    private final Socket socket;
    private final ChatDAO dao;
    private final ConnectionRegistry registry;

    private BufferedReader in;
    private BufferedWriter out;
    private long userId = -1;       // -1 = not authenticated yet
    private String userName;

    ClientHandler(Socket socket, ChatDAO dao, ConnectionRegistry registry) {
        this.socket = socket;
        this.dao = dao;
        this.registry = registry;
    }

    @Override
    public void run() {
        String address = String.valueOf(socket.getRemoteSocketAddress());
        try {
            socket.setSoTimeout(AUTH_TIMEOUT_MS); // a client that never authenticates is cut off
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

            if (!authenticate()) {
                return;
            }
            socket.setSoTimeout(0); // authenticated: the line may stay quiet as long as needed
            registry.add(userId, this);
            System.out.println("[Chat] " + userName + " connecté (" + address + ")");

            String line;
            while ((line = readLine()) != null) {
                if (!handle(line)) {
                    break;
                }
            }
        } catch (SocketTimeoutException e) {
            System.out.println("[Chat] " + address + " : authentification trop lente, connexion fermée.");
        } catch (IOException e) {
            // connection lost, or line too long: we simply close it
        } finally {
            if (userId != -1) {
                registry.remove(userId, this);
                System.out.println("[Chat] " + userName + " déconnecté");
            }
            try {
                socket.close();
            } catch (IOException ignored) {
                // nothing more to do
            }
        }
    }

    // ---------- step 1: who are you? ----------

    /** The first line must be "AUTH <token>". The token is checked in the database. */
    private boolean authenticate() throws IOException {
        String line = readLine();
        if (line == null) {
            return false;
        }
        String[] parts = line.split(" ", 2);
        if (!ChatProtocol.AUTH.equalsIgnoreCase(parts[0]) || parts.length < 2 || parts[1].isBlank()) {
            send(ChatProtocol.ERR + " Authentification requise : envoyez AUTH <token>.");
            return false;
        }
        try {
            Optional<ChatDAO.UserInfo> user = dao.findUserByToken(parts[1].trim());
            if (user.isEmpty()) {
                send(ChatProtocol.ERR + " Session invalide ou expirée.");
                return false;
            }
            userId = user.get().id();
            userName = user.get().fullName();
            send(ChatProtocol.OK + " AUTH " + userName);
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            send(ChatProtocol.ERR + " Erreur interne du serveur.");
            return false;
        }
    }

    // ---------- step 2: commands ----------

    /** Returns false when the connection must be closed. */
    private boolean handle(String line) {
        String[] parts = line.split(" ", 3);
        String command = parts[0].toUpperCase();
        try {
            switch (command) {
                case ChatProtocol.QUIT -> {
                    return false;
                }
                case ChatProtocol.HISTORY -> handleHistory(parts);
                case ChatProtocol.SEND -> handleSend(parts);
                default -> send(ChatProtocol.ERR + " Commande inconnue.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            send(ChatProtocol.ERR + " Erreur interne du serveur.");
        }
        return true;
    }

    private void handleHistory(String[] parts) throws SQLException {
        Long matchId = parseMatchId(parts);
        if (matchId == null || requireParticipant(matchId) == null) {
            return;
        }
        for (ChatDAO.StoredMessage message : dao.findHistory(matchId, HISTORY_LIMIT)) {
            send(toLine(message));
        }
        send(ChatProtocol.HISTORY_END + " " + matchId);
    }

    private void handleSend(String[] parts) throws SQLException {
        if (parts.length < 3) {
            send(ChatProtocol.ERR + " Format : SEND <matchId> <texte>");
            return;
        }
        Long matchId = parseMatchId(parts);
        if (matchId == null) {
            return;
        }
        String text = parts[2].strip();
        if (text.isEmpty()) {
            send(ChatProtocol.ERR + " Message vide.");
            return;
        }
        if (text.length() > ChatProtocol.MAX_MESSAGE_LENGTH) {
            send(ChatProtocol.ERR + " Message trop long (" + ChatProtocol.MAX_MESSAGE_LENGTH
                    + " caractères maximum).");
            return;
        }

        // Authorization: checked in the database at EVERY message
        ChatDAO.Participants participants = requireParticipant(matchId);
        if (participants == null) {
            return;
        }

        ChatDAO.StoredMessage stored = dao.insertMessage(matchId, userId, text);
        String line = toLine(stored);
        registry.sendTo(participants.lostOwnerId(), line);
        if (participants.foundOwnerId() != participants.lostOwnerId()) {
            registry.sendTo(participants.foundOwnerId(), line);
        }
    }

    // ---------- helpers ----------

    /** Returns the participants if this user belongs to the match; otherwise sends an error and returns null. */
    private ChatDAO.Participants requireParticipant(long matchId) throws SQLException {
        Optional<ChatDAO.Participants> participants = dao.findParticipants(matchId);
        if (participants.isEmpty()) {
            send(ChatProtocol.ERR + " Conversation introuvable.");
            return null;
        }
        if (!participants.get().includes(userId)) {
            send(ChatProtocol.ERR + " Accès refusé à cette conversation.");
            return null;
        }
        return participants.get();
    }

    private Long parseMatchId(String[] parts) {
        if (parts.length < 2) {
            send(ChatProtocol.ERR + " Identifiant de correspondance manquant.");
            return null;
        }
        try {
            return Long.parseLong(parts[1].trim());
        } catch (NumberFormatException e) {
            send(ChatProtocol.ERR + " Identifiant de correspondance invalide.");
            return null;
        }
    }

    private static String toLine(ChatDAO.StoredMessage m) {
        return ChatProtocol.MSG + " " + m.id() + " " + m.matchId() + " " + m.senderId() + " "
                + ChatProtocol.formatTime(m.sentAt()) + " " + m.content();
    }

    /** synchronized: several threads can write to the same client (its own handler and the others). */
    synchronized void send(String line) {
        try {
            out.write(line);
            out.write('\n');
            out.flush();
        } catch (IOException e) {
            // the reading loop will notice that the connection is broken
        }
    }

    /** Reads one line, but refuses lines longer than the limit (protection against memory abuse). */
    private String readLine() throws IOException {
        StringBuilder sb = new StringBuilder();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') {
                return sb.toString();
            }
            if (c != '\r') {
                sb.append((char) c);
            }
            if (sb.length() > ChatProtocol.MAX_LINE_LENGTH) {
                throw new IOException("Ligne trop longue");
            }
        }
        return sb.length() == 0 ? null : sb.toString(); // end of the stream
    }
}