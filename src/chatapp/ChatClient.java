package chatapp;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class ChatClient extends JFrame {
    private final JTextArea chatArea = new JTextArea();
    private final JTextField messageField = new JTextField();
    private final JLabel userLabel = new JLabel();
    private final JLabel statusDot = new JLabel("Online");

    private PrintWriter writer;
    private Socket socket;
    private String username;

    public ChatClient() {
        super("Chat Client");
        buildUi();
        connect();
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(480, 520);
        setLocationByPlatform(true);
        setLayout(new BorderLayout(10, 10));

        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);

        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(BorderFactory.createTitledBorder("Conversation"));

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(140, 0));
        sidebar.setBackground(new Color(39, 111, 183));
        sidebar.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        statusDot.setForeground(new Color(88, 230, 113));
        statusDot.setFont(statusDot.getFont().deriveFont(Font.BOLD, 14f));

        userLabel.setForeground(Color.WHITE);
        userLabel.setFont(userLabel.getFont().deriveFont(Font.BOLD, 14f));

        JPanel userBadge = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        userBadge.setOpaque(false);
        userBadge.add(statusDot);
        userBadge.add(userLabel);

        sidebar.add(userBadge, BorderLayout.NORTH);

        JButton sendButton = new JButton("Send");
        sendButton.addActionListener(event -> sendMessage());
        messageField.addActionListener(event -> sendMessage());

        JPanel inputPanel = new JPanel(new BorderLayout(8, 8));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        add(chatScroll, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);
        add(sidebar, BorderLayout.EAST);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                closeConnection();
            }
        });
    }

    private void connect() {
        username = JOptionPane.showInputDialog(this, "Choose a username:", "Connect", JOptionPane.QUESTION_MESSAGE);

        if (username == null || username.isBlank()) {
            dispose();
            return;
        }

        userLabel.setText("User: " + username.trim());

        Thread connectionThread = new Thread(() -> {
            try {
                socket = new Socket("127.0.0.1", 5050);
                BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                writer = new PrintWriter(socket.getOutputStream(), true);

                String line;
                while ((line = reader.readLine()) != null) {
                    if ("SUBMIT_NAME".equals(line)) {
                        writer.println(username.trim());
                    } else if ("NAME_TAKEN".equals(line)) {
                        showError("That username is already in use. Launch another client and choose a different name.");
                        closeConnection();
                        break;
                    } else if ("NAME_ACCEPTED".equals(line)) {
                        appendMessage("Connected to server.");
                        messageField.setEditable(true);
                        messageField.requestFocusInWindow();
                    } else if (line.startsWith("CHAT|")) {
                        appendMessage(line.substring(5));
                    } else if (line.startsWith("SYSTEM|")) {
                        appendMessage("[System] " + line.substring(7));
                    }
                }
            } catch (IOException exception) {
                showError("Unable to connect to server on localhost:5050.");
            } finally {
                closeConnection();
            }
        }, "chat-client-thread");

        connectionThread.setDaemon(true);
        connectionThread.start();
    }

    private void sendMessage() {
        String message = messageField.getText().trim();
        if (message.isEmpty() || writer == null) {
            return;
        }

        writer.println(message);
        messageField.setText("");
    }

    private void appendMessage(String text) {
        SwingUtilities.invokeLater(() -> chatArea.append(text + System.lineSeparator()));
    }

    private void showError(String message) {
        SwingUtilities.invokeLater(() ->
            JOptionPane.showMessageDialog(this, message, "Chat Client", JOptionPane.ERROR_MESSAGE)
        );
    }

    private void closeConnection() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
            // Best effort close.
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ChatClient client = new ChatClient();
            client.setVisible(true);
        });
    }
}
