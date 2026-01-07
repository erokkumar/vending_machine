package com.example.vendingmm.admin;

import com.jcraft.jsch.*;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.Scanner;
import java.util.Properties;

public class VendingAdmin {

     private static final String HOST = "192.168.1.40";
     private static final String USER = "pi";
     private static final String PASS = "bff";
     private static final int TIMEOUT = 10000;

     public static void main(String[] args) {
          Scanner scanner = new Scanner(System.in);
          while (true) {
               System.out.println("\n=== VENDING MACHINE ADMIN (Java) ===");
               System.out.println("1. Quick Dispense");
               System.out.println("2. Test All 60 Coils");
               System.out.println("3. View Logs");
               System.out.println("4. Exit");
               System.out.print("Select option: ");

               String choice = scanner.nextLine().trim();

               switch (choice) {
                    case "1":
                         quickDispense(scanner);
                         break;
                    case "2":
                         testAllCoils();
                         break;
                    case "3":
                         viewLogs();
                         break;
                    case "4":
                         System.out.println("Exiting...");
                         return;
                    default:
                         System.out.println("Invalid option.");
               }
          }
     }

     private static void quickDispense(Scanner scanner) {
          System.out.print("\nEnter Coil Number (e.g., 55): ");
          String coil = scanner.nextLine().trim();
          System.out.print("Enter Amount (default 500): ");
          String amountStr = scanner.nextLine().trim();
          int amount = amountStr.isEmpty() ? 500 : Integer.parseInt(amountStr);

          executeRemoteCommand("curl -s http://localhost:8080/api/v1/vend/" + coil + "/" + amount);
          System.out.println("Command sent. Checking logs...");
          try {
               Thread.sleep(2000);
          } catch (InterruptedException e) {
          }
          viewLogs(20);
     }

     private static void testAllCoils() {
          System.out.println("\nTesting ALL 60 Coils...");
          for (int i = 1; i <= 60; i++) {
               System.out.printf("Testing Coil #%02d... ", i);
               String response = executeRemoteCommand(
                         "timeout 5 curl -s http://localhost:8080/api/v1/vend/" + i + "/100");
               if (response.contains("Vend Completed")) {
                    System.out.println("SUCCESS");
               } else {
                    System.out.println("FAILED/UNCLEAR");
               }
               try {
                    Thread.sleep(1000);
               } catch (InterruptedException e) {
               }
          }
     }

     private static void viewLogs() {
          viewLogs(50);
     }

     private static void viewLogs(int lines) {
          System.out.println("\n--- REMOTE LOGS ---");
          String logs = executeRemoteCommand("tail -n " + lines + " /home/pi/vending.log");
          System.out.println(logs);
          System.out.println("-------------------");
     }

     private static String executeRemoteCommand(String command) {
          JSch jsch = new JSch();
          Session session = null;
          ChannelExec channel = null;
          StringBuilder output = new StringBuilder();
          try {
               session = jsch.getSession(USER, HOST, 22);
               session.setPassword(PASS);
               session.setConfig("StrictHostKeyChecking", "no");
               session.connect(TIMEOUT);

               channel = (ChannelExec) session.openChannel("exec");
               channel.setCommand(command);
               channel.setInputStream(null);

               InputStream in = channel.getInputStream();
               InputStream err = channel.getErrStream();
               channel.connect();

               byte[] tmp = new byte[1024];
               while (true) {
                    while (in.available() > 0) {
                         int i = in.read(tmp, 0, 1024);
                         if (i < 0)
                              break;
                         output.append(new String(tmp, 0, i));
                    }
                    while (err.available() > 0) {
                         int i = err.read(tmp, 0, 1024);
                         if (i < 0)
                              break;
                         output.append(new String(tmp, 0, i));
                    }
                    if (channel.isClosed()) {
                         if (in.available() > 0)
                              continue;
                         break;
                    }
                    try {
                         Thread.sleep(100);
                    } catch (Exception ee) {
                    }
               }
          } catch (Exception e) {
               e.printStackTrace();
               return "ERROR: " + e.getMessage();
          } finally {
               if (channel != null)
                    channel.disconnect();
               if (session != null)
                    session.disconnect();
          }
          return output.toString();
     }
}
