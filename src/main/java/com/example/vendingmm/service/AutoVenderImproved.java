package com.example.vendingmm.service;

import com.fazecast.jSerialComm.SerialPort;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;

public class AutoVenderImproved {

     private SerialPort port;
     private OutputStream out;
     private InputStream in;
     private int packNo = 1;

     // ========== IMPROVEMENTS FOR INTERMITTENT ISSUES ==========

     // Utility: Clear serial buffer before important operations
     private void clearBuffer() throws Exception {
          if (in.available() > 0) {
               byte[] trash = new byte[in.available()];
               in.read(trash);
               System.out.println("🗑️  Cleared " + trash.length + " bytes from buffer");
          }
     }

     // Utility: Wait with timeout
     private void waitMs(int ms) {
          try {
               Thread.sleep(ms);
          } catch (InterruptedException e) {
               Thread.currentThread().interrupt();
          }
     }

     // ========== UTILITY: Convert Bytes to Hex for logging ==========
     private String bytesToHex(byte[] bytes) {
          StringBuilder sb = new StringBuilder();
          for (byte b : bytes)
               sb.append(String.format("0x%02X ", b));
          return sb.toString().trim();
     }

     // ========== OPEN PORT WITH IMPROVEMENTS ==========
     public boolean openPort(String portName) {
          try {
               port = SerialPort.getCommPort(portName);
               port.setBaudRate(57600);
               port.setNumDataBits(8);
               port.setParity(SerialPort.NO_PARITY);
               port.setNumStopBits(SerialPort.ONE_STOP_BIT);

               // IMPROVEMENT: Increased timeout to 5000ms for better reliability
               port.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 5000, 0);

               if (port.openPort()) {
                    in = port.getInputStream();
                    out = port.getOutputStream();

                    // IMPROVEMENT: Clear any old data in buffer
                    waitMs(500); // Let port stabilize
                    clearBuffer();

                    System.out.println("✅ Serial Port Opened: " + portName);
                    return true;
               } else {
                    System.out.println("❌ Failed to open serial port.");
                    return false;
               }
          } catch (Exception e) {
               System.out.println("❌ Error opening port: " + e.getMessage());
               return false;
          }
     }

     // ========== SEND PACKET ==========
     private void sendCommand(byte command, byte[] data) throws Exception {
          int length = (data != null) ? data.length + 1 : 1;
          byte[] packet = new byte[5 + length];

          packet[0] = (byte) 0xFA;
          packet[1] = (byte) 0xFB;
          packet[2] = command;
          packet[3] = (byte) length;
          packet[4] = (byte) (packNo & 0xFF);

          if (data != null) {
               System.arraycopy(data, 0, packet, 5, data.length);
          }

          byte xor = 0;
          for (int i = 0; i < packet.length - 1; i++) {
               xor ^= packet[i];
          }
          packet[packet.length - 1] = xor;

          // IMPROVEMENT: Flush before sending to ensure clean state
          out.flush();
          out.write(packet);
          out.flush();

          System.out.println("📤 Sent: " + bytesToHex(packet));
          packNo = (packNo % 255) + 1;
     }

     // ========== SEND ACK ==========
     private void sendAck() throws Exception {
          byte[] ack = { (byte) 0xFA, (byte) 0xFB, 0x42, 0x00, 0x43 };
          out.flush(); // IMPROVEMENT: Flush before ACK
          out.write(ack);
          out.flush();
          System.out.println("📤 ACK Sent (0x42)");
     }

     // ========== WAIT FOR VMC ACK/READY WITH IMPROVEMENTS ==========
     private boolean waitForVmcReady(String stepName) throws Exception {
          byte[] buffer = new byte[1024];

          // IMPROVEMENT: Longer initial wait for VMC to process
          Thread.sleep(800); // Increased from 500ms

          int len = in.read(buffer);

          if (len > 0) {
               byte[] response = Arrays.copyOf(buffer, len);
               System.out.println("📥 VMC Response after " + stepName + ": " + bytesToHex(response));

               for (int i = 0; i < response.length - 2; i++) {
                    if (response[i] == (byte) 0xFA && response[i + 1] == (byte) 0xFB) {
                         byte command = response[i + 2];
                         if (command == 0x42) {
                              System.out.println("✅ VMC Acknowledged command.");
                              return true;
                         } else if (command == 0x41) {
                              System.out.println("📩 VMC sent POLL (0x41). Responding with ACK.");
                              sendAck();
                         } else {
                              System.out.println("⚠ VMC sent unsolicited command 0x" + String.format("%02X", command));
                              sendAck();
                         }
                    }
               }
          }

          Thread.sleep(200);
          return true;
     }

     // ========== VEND SEQUENCE ==========
     private void performVend(int selectionNumber, int amount) throws Exception {

          // Step 1: Send Money
          byte[] moneyData = {
                    0x01,
                    (byte) ((amount >> 24) & 0xFF),
                    (byte) ((amount >> 16) & 0xFF),
                    (byte) ((amount >> 8) & 0xFF),
                    (byte) (amount & 0xFF)
          };
          System.out.println("\n[1/3] Sending Money (0x27) for " + amount);
          sendCommand((byte) 0x27, moneyData);
          waitForVmcReady("Send Money");

          // IMPROVEMENT: Small delay between commands
          waitMs(300);

          // Step 2: Send Selection
          byte[] sel = {
                    (byte) ((selectionNumber >> 8) & 0xFF),
                    (byte) (selectionNumber & 0xFF)
          };
          System.out.println("\n[2/3] Sending Selection (0x03) for " + selectionNumber);
          sendCommand((byte) 0x03, sel);
          waitForVmcReady("Send Selection");

          // IMPROVEMENT: Small delay before drive command
          waitMs(300);

          // Step 3: Send Drive
          byte[] drive = {
                    0x01,
                    0x00,
                    (byte) ((selectionNumber >> 8) & 0xFF),
                    (byte) (selectionNumber & 0xFF)
          };
          System.out.println("\n[3/3] Sending Drive/Dispatch (0x06)");
          sendCommand((byte) 0x06, drive);

          System.out.println("🚚 Dispatch Command Sent. Waiting for VMC Status...");
     }

     // ========== IMPROVED VEND PROCESS ==========
     public void vendSelectionOnce(int selectionNumber, int amount) throws Exception {

          byte[] buffer = new byte[1024];
          System.out.println("\n====================================");
          System.out.println("Starting Vend: Sel=" + selectionNumber + ", Amt=" + amount);
          System.out.println("====================================");

          // IMPROVEMENT: Clear buffer before starting
          System.out.println("🗑️  Clearing old data from buffer...");
          clearBuffer();
          waitMs(500);

          System.out.println("⏳ Waiting for initial POLL...");

          // IMPROVEMENT: Longer wait for POLL (up to 10 seconds)
          int pollWaitTime = 0;
          int len = 0;

          while (pollWaitTime < 10000 && len <= 0) {
               len = in.read(buffer);
               if (len <= 0) {
                    waitMs(500);
                    pollWaitTime += 500;
               }
          }

          if (len <= 0) {
               System.out.println("❌ No POLL received after 10 seconds. VMC might be OFF or busy.");
               return;
          }

          byte[] initialData = Arrays.copyOf(buffer, len);
          System.out.println("📥 VMC Response (Initial): " + bytesToHex(initialData));

          boolean pollFound = false;
          for (int i = 0; i < initialData.length - 2; i++) {
               if (initialData[i] == (byte) 0xFA && initialData[i + 1] == (byte) 0xFB && initialData[i + 2] == 0x41) {
                    System.out.println("📩 POLL Received. Sending ACK.");
                    pollFound = true;
                    break;
               }
          }

          if (pollFound) {
               sendAck();

               // IMPROVEMENT: Longer delay after ACK
               waitMs(500);

               // IMPROVEMENT: Increased retry attempts
               int retry = 0;
               boolean success = false;

               do {
                    performVend(selectionNumber, amount);

                    // IMPROVEMENT: Longer wait for status
                    waitMs(1000);

                    len = in.read(buffer);
                    if (len > 0) {
                         byte[] response = Arrays.copyOf(buffer, len);
                         System.out.println("📥 VMC Status Response: " + bytesToHex(response));

                         for (int i = 0; i < response.length - 3; i++) {
                              if (response[i] == (byte) 0xFA &&
                                        response[i + 1] == (byte) 0xFB &&
                                        response[i + 2] == 0x02 &&
                                        response[i + 3] == 0x04) {

                                   byte status = response[i + 5];

                                   switch (status) {
                                        case 0x02:
                                             System.out.println("✅ Product Dispensed Successfully!");
                                             success = true;
                                             break;
                                        case 0x03:
                                             System.out.println("❌ Out of Stock.");
                                             return;
                                        case 0x04:
                                             System.out.println("⚠ Jam Detected.");
                                             break;
                                        case 0x05:
                                             System.out.println("⚠ Drop Sensor Timeout.");
                                             return;
                                        default:
                                             System.out.println("❓ Unknown Status: 0x" + String.format("%02X", status));
                                   }

                                   sendAck();
                                   break;
                              }
                         }
                    } else {
                         System.out.println("❌ No status received.");
                    }

                    retry++;

                    // IMPROVEMENT: Longer delay between retries
                    if (!success && retry < 3) {
                         System.out.println("⏳ Waiting 3 seconds before retry...");
                         waitMs(3000);
                         clearBuffer(); // Clear buffer before retry
                    }

               } while (!success && retry < 3); // IMPROVEMENT: 3 retries instead of 2

               if (success) {
                    System.out.println("🎉 Vend complete.");
               } else {
                    System.out.println("🛑 Vend failed after " + retry + " attempts.");
               }

          } else {
               System.out.println("⚠ No POLL received. Cannot start vend.");
          }
     }

     // ========== CLOSE PORT ==========
     public void closePort() {
          try {
               if (port != null && port.isOpen()) {
                    in.close();
                    out.close();
                    port.closePort();
                    System.out.println("\n🔌 Port Closed");
               }
          } catch (Exception e) {
               System.out.println("❌ Error Closing Port: " + e.getMessage());
          }
     }
}
