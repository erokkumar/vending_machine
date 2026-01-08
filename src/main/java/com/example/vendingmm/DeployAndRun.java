package com.example.vendingmm;

import com.jcraft.jsch.*;
import java.io.*;
import java.util.Properties;

public class DeployAndRun {

     private static final String HOST = "192.168.1.40";
     private static final String USER = "pi";
     private static final String PASS = "bff";
     private static final String LOCAL_JAR = "target/vendingmm-0.0.1-SNAPSHOT.jar";
     private static final String REMOTE_DIR = "/home/pi/";
     private static final String REMOTE_FILE = "vendingmm.jar";

     public static void main(String[] args) {
          System.out.println("🚀 DEPLOYING & STARTING ON RASPBERRY PI (" + HOST + ")...");

          File jar = new File(LOCAL_JAR);
          if (!jar.exists()) {
               System.err.println("❌ JAR not found. Run 'mvn package' first!");
               return;
          }

          JSch jsch = new JSch();
          Session session = null;

          try {
               session = jsch.getSession(USER, HOST, 22);
               session.setPassword(PASS);
               Properties config = new Properties();
               config.put("StrictHostKeyChecking", "no");
               session.setConfig(config);

               System.out.println("🔌 Connecting to Pi...");
               session.connect();

               // 1. Upload
               System.out.println("📤 Uploading JAR (" + (jar.length() / 1024 / 1024) + " MB)...");
               ChannelSftp sftp = (ChannelSftp) session.openChannel("sftp");
               sftp.connect();
               sftp.put(new FileInputStream(jar), REMOTE_DIR + REMOTE_FILE);
               sftp.exit();
               System.out.println("✅ Upload Complete.");

               // 2. Kill existing process
               System.out.println("🛑 Stopping any running instances...");
               exec(session, "pkill -f vendingmm.jar");
               Thread.sleep(1000); // Wait for cleanup

               // 3. Run new jar in background
               System.out.println("▶ Starting Application on Pi...");
               // nohup to keep running after exit, redirect logs
               String runCmd = "nohup java -jar " + REMOTE_DIR + REMOTE_FILE + " > " + REMOTE_DIR
                         + "vending.log 2>&1 &";
               exec(session, runCmd);

               System.out.println("🎉 SUCCESS! Application is starting on the Pi.");
               System.out.println("👉 Please wait 20-30 seconds for it to boot.");
               System.out.println("👉 Access: http://" + HOST + ":8080");

          } catch (Exception e) {
               e.printStackTrace();
          } finally {
               if (session != null)
                    session.disconnect();
          }
     }

     private static void exec(Session session, String command) throws Exception {
          ChannelExec channel = (ChannelExec) session.openChannel("exec");
          channel.setCommand(command);
          channel.connect();

          // Wait a bit for command to fire (async)
          Thread.sleep(500);
          channel.disconnect();
     }
}
