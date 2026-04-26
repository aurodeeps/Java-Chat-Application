package chatapp;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

public class ChatServer extends JFrame {
    private static final int PORT = 5050;

    private final JTextArea messageArea = new JTextArea();
    private final JPanel userPanel = new JPanel();
    private final JLabel statusLabel = new JLabel("Offline");
    private final JButton startButton = new JButton("Start Server");
    private final ChatServerCore serverCore = new ChatServerCore();

    public ChatServer(boolean autoStart) {
        super("Chat Server");
        buildUi();
        wireServerEvents();

        if (autoStart) {
            SwingUtilities.invokeLater(this::startServer);
        }
    }

    private void buildUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(860, 540);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));

        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);

        JScrollPane messageScroll = new JScrollPane(messageArea);
        messageScroll.setBorder(BorderFactory.createTitledBorder("Messages"));

        userPanel.setLayout(new BoxLayout(userPanel, BoxLayout.Y_AXIS));
        userPanel.setBorder(BorderFactory.createTitledBorder("Connected Users"));
        userPanel.setBackground(new Color(232, 244, 255));

        JScrollPane userScroll = new JScrollPane(userPanel);
        userScroll.setPreferredSize(new Dimension(220, 0));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topBar.add(startButton);
        topBar.add(statusLabel);

        startButton.addActionListener(event -> startServer());

        add(topBar, BorderLayout.NORTH);
        add(messageScroll, BorderLayout.CENTER);
        add(userScroll, BorderLayout.EAST);
    }

    private void wireServerEvents() {
        serverCore.setListener(new ChatServerCore.ServerEventListener() {
            @Override
            public void onServerMessage(String message) {
                appendLine("[Server] " + message);
            }

            @Override
            public void onChatMessage(String message) {
                appendLine(message);
            }

            @Override
            public void onUsersChanged(List<String> usernames) {
                refreshUserPanel(usernames);
            }
        });
    }

    private void startServer() {
        if (serverCore.isRunning()) {
            return;
        }

        if (serverCore.start(PORT)) {
            startButton.setEnabled(false);
            statusLabel.setText("Listening on port " + PORT);
        } else {
            statusLabel.setText("Failed to start");
        }
    }

    private void appendLine(String text) {
        SwingUtilities.invokeLater(() -> messageArea.append(text + System.lineSeparator()));
    }

    private void refreshUserPanel(List<String> usernames) {
        SwingUtilities.invokeLater(() -> {
            userPanel.removeAll();

            if (usernames.isEmpty()) {
                JLabel emptyLabel = new JLabel("No users connected");
                emptyLabel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
                userPanel.add(emptyLabel);
            } else {
                for (String username : usernames) {
                    JLabel label = new JLabel(username);
                    label.setOpaque(true);
                    label.setBackground(new Color(92, 214, 110));
                    label.setForeground(Color.BLACK);
                    label.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
                    label.setAlignmentX(LEFT_ALIGNMENT);
                    userPanel.add(label);
                }
            }

            userPanel.revalidate();
            userPanel.repaint();
        });
    }

    public static void main(String[] args) {
        boolean autoStart = args.length > 0 && "--auto-start".equals(args[0]);
        SwingUtilities.invokeLater(() -> {
            ChatServer server = new ChatServer(autoStart);
            server.setVisible(true);
            server.refreshUserPanel(List.of());
        });
    }
}
