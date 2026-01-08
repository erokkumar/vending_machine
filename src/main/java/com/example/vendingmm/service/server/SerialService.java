package com.example.vendingmm.service.server;

import com.example.vendingmm.service.AutoVender;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;

@Service
@ConditionalOnProperty(name = "vending.mode", havingValue = "server")
public class SerialService {

    private static final Logger logger = LoggerFactory.getLogger(SerialService.class);

    private final AutoVender vender = new AutoVender();

    @Value("${vending.serial.port:/dev/ttyUSB0}")
    private String serialPort;

    private boolean mockMode = false;
    private volatile boolean isConnected = false;

    @PostConstruct
    public void start() {

        String os = System.getProperty("os.name").toLowerCase();

        if (os.contains("win")) {
            logger.warn("⚠ Windows detected. Switching to MOCK MODE for UI Testing.");
            mockMode = true;
            isConnected = true;
            return;
        }

        logger.info("🚀 Starting Serial Service on Linux (Raspberry Pi)");
        logger.info("Using serial port: {}", serialPort);

        new Thread(() -> {
            try {
                isConnected = vender.openPort(serialPort);

                if (isConnected) {
                    logger.info("✅ Serial port {} opened successfully", serialPort);
                } else {
                    logger.error("❌ Failed to open serial port {}", serialPort);
                }
            } catch (Exception e) {
                logger.error("❌ Serial error: {}", e.getMessage(), e);
            }
        }, "SerialPortThread").start();
    }

    public String vend(int sel, int amount) {

        if (mockMode) {
            logger.info("🛠 [MOCK VEND] Dispensing Coil {} for Amount {}", sel, amount);
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
            } // Simulate delay
            return "Vend Completed (MOCK)";
        }

        if (!isConnected) {
            return "ERROR: Serial service not connected (Pi only)";
        }

        try {
            logger.info("🔄 Starting Vend: Coil {}, Amount {}", sel, amount);
            vender.vendSelectionOnce(sel, amount);
            logger.info("✅ Vend Completed for Coil {}", sel);
            return "Vend Completed";
        } catch (Exception e) {
            logger.error("❌ Vend Failed: {}", e.getMessage());
            return "ERROR: " + e.getMessage();
        }
    }

    public boolean isConnected() {
        return isConnected;
    }

    @PreDestroy
    public void stop() {
        if (isConnected) {
            vender.closePort();
            isConnected = false;
        }
    }
}
