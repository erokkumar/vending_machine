package com.example.vendingmm.service;

import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Service
public class SerialService {

    private final AutoVender vender = new AutoVender();

    @org.springframework.beans.factory.annotation.Value("${vending.serial.port}")
    private String serialPort;

    @PostConstruct
    public void start() {
        new Thread(() -> {
            vender.openPort(serialPort);
        }).start();
    }

    public String vend(int sel, int amount) {
        try {
            vender.vendSelectionOnce(sel, amount);
            return "Vend Completed";
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    @PreDestroy
    public void stop() {
        vender.closePort();
    }
}
