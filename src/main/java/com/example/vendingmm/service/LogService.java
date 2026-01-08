package com.example.vendingmm.service;

import org.springframework.stereotype.Service;
import java.util.LinkedList;
import java.util.List;
import java.text.SimpleDateFormat;
import java.util.Date;

@Service
public class LogService {

     private final LinkedList<String> logs = new LinkedList<>();
     private final int MAX_LOGS = 50;
     private final SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");

     public synchronized void addLog(String message) {
          String timestamp = sdf.format(new Date());
          logs.addFirst("[" + timestamp + "] " + message);
          if (logs.size() > MAX_LOGS) {
               logs.removeLast();
          }
     }

     public synchronized List<String> getLogs() {
          return new LinkedList<>(logs);
     }
}
