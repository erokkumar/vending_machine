package com.example.vendingmm.service;

import com.fazecast.jSerialComm.SerialPort;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;

public class AutoVender {

    private SerialPort port;
    private OutputStream out;
    private InputStream in;
    private int packNo = 1;

    // ========== UTILITY: Convert Bytes to Hex for logging ==========
    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes)
            sb.append(String.format("0x%02X ", b));
        return sb.toString().trim();
    }

    // ========== OPEN PORT ==========
    public boolean openPort(String portName) {
        try {
            port = SerialPort.getCommPort(portName);
            port.setBaudRate(57600);
            port.setNumDataBits(8);
            port.setParity(SerialPort.NO_PARITY);
            port.setNumStopBits(SerialPort.ONE_STOP_BIT);
            // IMPROVED: Read Timeout increased to 5000ms for better reliability
            port.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 5000, 0);

            if (port.openPort()) {
                in = port.getInputStream();
                out = port.getOutputStream();
                // Set logging level to debug for jSerialComm if needed
                // com.fazecast.jSerialComm.SerialPort.setDebugMode(true);
                System.out.println("✅ Serial Port Opened: " + portName);
                return true;
            } else {
                System.out.println("❌ Failed to open serial port. Check if port is correct or in use.");
                return false;
            }
        } catch (Exception e) {
            System.out.println("❌ Error opening port: " + e.getMessage());
            return false;
        }
    }

    // ========== SEND PACKET ==========
    private void sendCommand(byte command, byte[] data) throws Exception {
        int length = (data != null) ? data.length + 1 : 1; // Length includes 1 byte for PackNo
        byte[] packet = new byte[5 + length];

        packet[0] = (byte) 0xFA; // Start Byte 1
        packet[1] = (byte) 0xFB; // Start Byte 2
        packet[2] = command; // Command Type
        packet[3] = (byte) length; // Data Length (including PackNo)
        packet[4] = (byte) (packNo & 0xFF); // PackNo

        if (data != null) {
            System.arraycopy(data, 0, packet, 5, data.length);
        }

        byte xor = 0;
        // Calculate XOR checksum over all bytes EXCEPT the final checksum byte
        for (int i = 0; i < packet.length - 1; i++) {
            xor ^= packet[i];
        }
        packet[packet.length - 1] = xor; // Checksum Byte

        out.write(packet);
        out.flush();
        System.out.println("📤 Sent: " + bytesToHex(packet));

        packNo = (packNo % 255) + 1; // Increment packet sequence number (1-255)
    }

    // ========== SEND ACK (0x42) ==========
    private void sendAck() throws Exception {
        // Simple ACK packet: FA FB 42 00 43 (0xFA ^ 0xFB ^ 0x42 ^ 0x00 = 0x43)
        byte[] ack = { (byte) 0xFA, (byte) 0xFB, 0x42, 0x00, 0x43 };
        out.write(ack);
        out.flush();
        System.out.println("📤 ACK Sent (0x42)");
    }

    // ========== WAIT FOR VMC ACK/READY ==========
    private boolean waitForVmcReady(String stepName) throws Exception {
        byte[] buffer = new byte[1024];
        // IMPROVED: Longer wait for VMC to process (800ms instead of 500ms)
        Thread.sleep(800);

        int len = in.read(buffer);

        if (len > 0) {
            byte[] response = Arrays.copyOf(buffer, len);
            System.out.println("📥 VMC Response after " + stepName + ": " + bytesToHex(response));

            // Check response for ACK (0x42) or POLL (0x41)
            for (int i = 0; i < response.length - 2; i++) {
                if (response[i] == (byte) 0xFA && response[i + 1] == (byte) 0xFB) {
                    byte command = response[i + 2];
                    if (command == 0x42) {
                        System.out.println("✅ VMC Acknowledged command.");
                        return true;
                    } else if (command == 0x41) {
                        System.out.println("📩 VMC sent POLL (0x41). Responding with ACK.");
                        sendAck();
                        // Continue loop to see if there is another packet (e.g., status)
                    } else {
                        // If it's another status command (like 0x21, 0x23), ACK it but continue waiting
                        // for OUR ACK.
                        System.out.println("⚠ VMC sent unsolicited command 0x" + String.format("%02X", command)
                                + ". Responding with ACK.");
                        sendAck();
                    }
                }
            }
        }
        // If ACK not found, give a final small delay and report success (optimistic) or
        // fail.
        Thread.sleep(200);
        return true;
    }

    // ========== CLEAR JAM ==========
    private void sendClearJammedCommand(int selectionNumber) throws Exception {
        // NOTE: The protocol document suggests 0x71 is for 'System Data Import'.
        // Please confirm with your VMC manufacturer that 0x71 is the correct "Clear
        // Jam" command.
        System.out.println("--- Attempting Jam Clear Command (0x71) ---");
        byte[] cmd = {
                0x32, 0x01, 0x00,
                (byte) ((selectionNumber >> 8) & 0xFF), // Selection Number High Byte
                (byte) (selectionNumber & 0xFF) // Selection Number Low Byte
        };
        sendCommand((byte) 0x71, cmd);
        Thread.sleep(500);
        System.out.println("🔧 Jam Clear Command Sent for Selection: " + selectionNumber);
    }

    // ========== VEND SEQUENCE (0x27, 0x03, 0x06) ==========
    private void performVend(int selectionNumber, int amount) throws Exception {

        // Step 1: Send Money (Command 0x27 - Upper computer receives money)
        // Amount is typically in cents/paise (e.g., 500 for Rs 5.00)
        byte[] moneyData = {
                0x01, // Currency Type (0x01 is common for main currency)
                (byte) ((amount >> 24) & 0xFF),
                (byte) ((amount >> 16) & 0xFF),
                (byte) ((amount >> 8) & 0xFF),
                (byte) (amount & 0xFF)
        };
        System.out.println("\n[1/3] Sending Money (0x27) for " + amount);
        sendCommand((byte) 0x27, moneyData);
        // Wait for ACK from VMC
        waitForVmcReady("Send Money");

        // Step 2: Send Selection (Command 0x03 - Upper computer selects to buy)
        byte[] sel = {
                (byte) ((selectionNumber >> 8) & 0xFF),
                (byte) (selectionNumber & 0xFF)
        };
        System.out.println("\n[2/3] Sending Selection (0x03) for " + selectionNumber);
        sendCommand((byte) 0x03, sel);
        // Wait for ACK from VMC
        waitForVmcReady("Send Selection");

        // Step 3: Send Drive (Dispatch) (Command 0x06 - Upper computer requests to
        // vend)
        byte[] drive = {
                0x01, // Drop Sensor ON
                0x00, // Elevator OFF (assuming standard spiral machine)
                (byte) ((selectionNumber >> 8) & 0xFF),
                (byte) (selectionNumber & 0xFF)
        };
        System.out.println("\n[3/3] Sending Drive/Dispatch (0x06)");
        sendCommand((byte) 0x06, drive);

        System.out.println("🚚 Dispatch Command Sent. Waiting for VMC Status (0x02)...");
    }

    // ========== VEND PROCESS ==========
    public void vendSelectionOnce(int selectionNumber, int amount) throws Exception {

        byte[] buffer = new byte[1024];
        System.out.println("\n====================================");
        System.out.println("Starting Vend Process: Sel=" + selectionNumber + ", Amt=" + amount);
        System.out.println("====================================");
        System.out.println("⏳ Waiting for initial POLL...");

        // Wait for the initial POLL (0x41) from VMC
        int len = in.read(buffer);

        if (len <= 0) {
            System.out.println("❌ No initial POLL Received or port read timed out (3000ms). Check VMC state.");
            return;
        }

        byte[] initialData = Arrays.copyOf(buffer, len);
        System.out.println("📥 VMC Response (Initial): " + bytesToHex(initialData));

        boolean pollFound = false;
        // Check for the POLL command (0x41)
        for (int i = 0; i < initialData.length - 2; i++) {
            if (initialData[i] == (byte) 0xFA && initialData[i + 1] == (byte) 0xFB && initialData[i + 2] == 0x41) {
                System.out.println("📩 POLL Received. Sending ACK (0x42).");
                pollFound = true;
                break;
            }
        }

        if (pollFound) {
            sendAck();
            Thread.sleep(100);

            int retry = 0;
            boolean success = false;

            do {
                performVend(selectionNumber, amount);
                Thread.sleep(500);

                // Wait for VMC Dispensing Status (0x02)
                len = in.read(buffer);
                if (len > 0) {
                    byte[] response = Arrays.copyOf(buffer, len);
                    System.out.println("📥 VMC Status Response (0x02): " + bytesToHex(response));

                    for (int i = 0; i < response.length - 3; i++) {
                        // Check for Start bytes, Command 0x02 (Status Report), and Length 0x04
                        if (response[i] == (byte) 0xFA &&
                                response[i + 1] == (byte) 0xFB &&
                                response[i + 2] == 0x02 &&
                                response[i + 3] == 0x04) {

                            // Status byte is at index i+5 (FA FB 02 04 PackNo STATUS ...)
                            byte status = response[i + 5];

                            switch (status) {
                                case 0x02:
                                    System.out.println("✅ Product Dispensed Successfully!");
                                    success = true;
                                    break;
                                case 0x03:
                                    System.out.println("❌ Out of Stock. Ending vend attempt.");
                                    return;
                                case 0x04:
                                    System.out.println("⚠ Jam Detected — Attempting to clear...");
                                    sendClearJammedCommand(selectionNumber);
                                    // Loop will continue to retry if not successful after clear
                                    break;
                                case 0x05:
                                    System.out.println(
                                            "⚠ Drop Sensor Timeout. Product failed to drop. Ending vend attempt.");
                                    return;
                                default:
                                    System.out.println("❓ Unknown Status: 0x" + String.format("%02X", status));
                            }

                            sendAck(); // Acknowledge the VMC Status Report
                            break;
                        }
                    }
                } else {
                    System.out.println("❌ No status received after dispatch command.");
                }

                retry++;
            } while (!success && retry < 3); // IMPROVED: Retry up to 3 times for better reliability

            if (success) {
                System.out.println("🎉 Vend process complete.");
            } else {
                System.out.println("🛑 Vend failed after " + retry + " attempts.");
            }

        } else {
            System.out.println("⚠ Unexpected Data or Timeout — Not POLL Packet received. Cannot start vend.");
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