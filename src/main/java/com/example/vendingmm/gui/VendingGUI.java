package com.example.vendingmm.gui;

import com.jcraft.jsch.*;
import javax.swing.*;
import java.awt.*;
import java.io.InputStream;

public class VendingGUI extends JFrame {

     private static final String HOST = "192.168.1.40";
     private static final String USER = "pi";
     private static final String PASS = "bff";

     private JTextField coilField;
     private JTextField amountField;
     private JButton dispenseButton;
     private JTextArea logArea;
     private JLabel statusLabel;
     private Session session;

     public VendingGUI() {
          setTitle("Vending Machine Control");
          setSize(800, 600);
          setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
          setLayout(new BorderLayout(10, 10));

          // Top Panel - Input Controls
          JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
          topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

          topPanel.add(new JLabel("Coil Number:"));
          coilField = new JTextField("55", 5);
          topPanel.add(coilField);

          topPanel.add(new JLabel("Amount (paise):"));
          amountField = new JTextField("500", 8);
          topPanel.add(amountField);

          dispenseButton = new JButton("🎰 Dispense");
          dispenseButton.setFont(new Font("Arial", Font.BOLD, 14));
          dispenseButton.setBackground(new Color(76, 175, 80));
          dispenseButton.setForeground(Color.WHITE);
          dispenseButton.setFocusPainted(false);
          dispenseButton.addActionListener(e -> dispenseItem());
          topPanel.add(dispenseButton);

          JButton refreshLogsButton = new JButton("🔄 Refresh Logs");
          refreshLogsButton.addActionListener(e -> refreshLogs());
          topPanel.add(refreshLogsButton);

          add(topPanel, BorderLayout.NORTH);

          // Center Panel - Logs
          JPanel centerPanel = new JPanel(new BorderLayout());
          centerPanel.setBorder(BorderFactory.createTitledBorder("Live Logs"));

          logArea = new JTextArea();
          logArea.setEditable(false);
          logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
          logArea.setBackground(new Color(30, 30, 30));
          logArea.setForeground(new Color(0, 255, 0));
          JScrollPane scrollPane = new JScrollPane(logArea);
          centerPanel.add(scrollPane, BorderLayout.CENTER);

          add(centerPanel, BorderLayout.CENTER);

          // Bottom Panel - Status
          JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
          statusLabel = new JLabel("Status: Initializing...");
          statusLabel.setFont(new Font("Arial", Font.PLAIN, 12));
          bottomPanel.add(statusLabel);
          add(bottomPanel, BorderLayout.SOUTH);

          // Connect to Pi
          connectToPi();
     }

     private void connectToPi() {
          new Thread(() -> {
               try {
                    JSch jsch = new JSch();
                    session = jsch.getSession(USER, HOST, 22);
                    session.setPassword(PASS);
                    session.setConfig("StrictHostKeyChecking", "no");
                    session.connect(10000);

                    SwingUtilities.invokeLater(() -> {
                         statusLabel.setText("Status: ✅ Connected to Pi (" + HOST + ")");
                         statusLabel.setForeground(new Color(76, 175, 80));
                         dispenseButton.setEnabled(true);
                    });

                    // Load initial logs
                    refreshLogs();

               } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                         statusLabel.setText("Status: ❌ Connection Failed - " + e.getMessage());
                         statusLabel.setForeground(Color.RED);
                         dispenseButton.setEnabled(false);
                    });
               }
          }).start();
     }

     private void dispenseItem() {
          String coil = coilField.getText().trim();
          String amount = amountField.getText().trim();

          if (coil.isEmpty() || amount.isEmpty()) {
               JOptionPane.showMessageDialog(this, "Please enter both coil number and amount!",
                         "Input Error", JOptionPane.ERROR_MESSAGE);
               return;
          }

          dispenseButton.setEnabled(false);
          statusLabel.setText("Status: 🔄 Dispensing Coil #" + coil + "...");

          new Thread(() -> {
               try {
                    String cmd = "curl -s http://localhost:8080/api/v1/vend/" + coil + "/" + amount;
                    String response = executeCommand(cmd);

                    SwingUtilities.invokeLater(() -> {
                         logArea.append("\n=== DISPENSE REQUEST ===\n");
                         logArea.append("Coil: " + coil + ", Amount: " + amount + "\n");
                         logArea.append("Response: " + response + "\n");
                         logArea.append("========================\n\n");
                         logArea.setCaretPosition(logArea.getDocument().getLength());
                    });

                    // Wait and refresh logs
                    Thread.sleep(2000);
                    refreshLogs();

                    SwingUtilities.invokeLater(() -> {
                         statusLabel.setText("Status: ✅ Dispense completed for Coil #" + coil);
                         dispenseButton.setEnabled(true);
                    });

               } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                         statusLabel.setText("Status: ❌ Dispense failed - " + e.getMessage());
                         statusLabel.setForeground(Color.RED);
                         dispenseButton.setEnabled(true);
                    });
               }
          }).start();
     }

     private void refreshLogs() {
          new Thread(() -> {
               try {
                    String logs = executeCommand("tail -n 50 /home/pi/vending.log");
                    SwingUtilities.invokeLater(() -> {
                         logArea.setText(logs);
                         logArea.setCaretPosition(logArea.getDocument().getLength());
                    });
               } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                         logArea.append("\n[ERROR] Failed to fetch logs: " + e.getMessage() + "\n");
                    });
               }
          }).start();
     }

     private String executeCommand(String command) throws Exception {
          if (session == null || !session.isConnected()) {
               throw new Exception("Not connected to Pi");
          }

          ChannelExec channel = (ChannelExec) session.openChannel("exec");
          channel.setCommand(command);
          channel.setInputStream(null);

          InputStream in = channel.getInputStream();
          channel.connect();

          StringBuilder output = new StringBuilder();
          byte[] tmp = new byte[1024];
          while (true) {
               while (in.available() > 0) {
                    int i = in.read(tmp, 0, 1024);
                    if (i < 0)
                         break;
                    output.append(new String(tmp, 0, i));
               }
               if (channel.isClosed()) {
                    if (in.available() > 0)
                         continue;
                    break;
               }
               Thread.sleep(100);
          }

          channel.disconnect();
          return output.toString();
     }

     public static void main(String[] args) {
          SwingUtilities.invokeLater(() -> {
               try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
               } catch (Exception e) {
                    e.printStackTrace();
               }

               VendingGUI gui = new VendingGUI();
               gui.setVisible(true);
          });
     }
}
