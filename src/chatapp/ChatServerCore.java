package chatapp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ChatServerCore {
    public interface ServerEventListener {
        void onServerMessage(String message);
        void onChatMessage(String message);
        void onUsersChanged(List<String> usernames);
    }

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private volatile boolean running;
    private ServerSocket serverSocket;
    private ServerEventListener listener = new NoOpListener();

    public void setListener(ServerEventListener listener) {
        this.listener = listener == null ? new NoOpListener() : listener;
    }

    public boolean start(int port) {
        if (running) {
            return true;
        }

        try {
            serverSocket = new ServerSocket(port);
            running = true;
        } catch (IOException exception) {
            listener.onServerMessage("Unable to start on port " + port + ": " + exception.getMessage());
            return false;
        }

        listener.onServerMessage("Server started on port " + port + ".");

        Thread acceptThread = new Thread(() -> acceptLoop(port), "chat-server-accept");
        acceptThread.start();
        return true;
    }

    public boolean isRunning() {
        return running;
    }

    private void acceptLoop(int port) {
        listener.onServerMessage("Waiting for clients on port " + port + ".");

        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                new ClientHandler(clientSocket).start();
            } catch (IOException exception) {
                if (running) {
                    listener.onServerMessage("Server error: " + exception.getMessage());
                }
                running = false;
            }
        }
    }

    private void broadcast(String message) {
        for (ClientHandler client : clients.values()) {
            client.send(message);
        }
    }

    private void notifyUsersChanged() {
        List<String> usernames = new ArrayList<>(clients.keySet());
        usernames.sort(String::compareToIgnoreCase);
        listener.onUsersChanged(usernames);
    }

    private String timestamped(String text) {
        return "[" + LocalTime.now().format(TIME_FORMAT) + "] " + text;
    }

    private class ClientHandler extends Thread {
        private final Socket socket;
        private PrintWriter writer;
        private String username;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (
                BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter socketWriter = new PrintWriter(socket.getOutputStream(), true)
            ) {
                writer = socketWriter;
                socketWriter.println("SUBMIT_NAME");

                String proposedName = reader.readLine();
                if (proposedName == null || proposedName.isBlank()) {
                    return;
                }

                username = proposedName.trim();

                if (clients.putIfAbsent(username, this) != null) {
                    socketWriter.println("NAME_TAKEN");
                    return;
                }

                socketWriter.println("NAME_ACCEPTED");
                listener.onServerMessage(timestamped(username + " joined the chat."));
                notifyUsersChanged();
                broadcast("SYSTEM|" + username + " joined the chat.");

                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isBlank()) {
                        continue;
                    }

                    String formattedMessage = timestamped(username + ": " + line);
                    listener.onChatMessage(formattedMessage);
                    broadcast("CHAT|" + formattedMessage);
                }
            } catch (IOException exception) {
                if (running) {
                    listener.onServerMessage("Connection issue: " + exception.getMessage());
                }
            } finally {
                disconnect();
            }
        }

        void send(String message) {
            if (writer != null) {
                writer.println(message);
            }
        }

        private void disconnect() {
            if (username != null && clients.remove(username) != null) {
                listener.onServerMessage(timestamped(username + " left the chat."));
                notifyUsersChanged();
                broadcast("SYSTEM|" + username + " left the chat.");
            }

            try {
                socket.close();
            } catch (IOException ignored) {
                // Best effort close.
            }
        }
    }

    private static class NoOpListener implements ServerEventListener {
        @Override
        public void onServerMessage(String message) {
        }

        @Override
        public void onChatMessage(String message) {
        }

        @Override
        public void onUsersChanged(List<String> usernames) {
        }
    }

    public static void main(String[] args) throws Exception {
        ChatServerCore server = new ChatServerCore();
        server.setListener(new ServerEventListener() {
            @Override
            public void onServerMessage(String message) {
                System.out.println(message);
            }

            @Override
            public void onChatMessage(String message) {
                System.out.println(message);
            }

            @Override
            public void onUsersChanged(List<String> usernames) {
                System.out.println("Users: " + usernames);
            }
        });

        if (!server.start(5050)) {
            System.exit(1);
        }

        Thread.currentThread().join();
    }
}
