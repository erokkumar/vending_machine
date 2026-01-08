package com.example.vendingmm.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@ConditionalOnProperty(name = "vending.mode", havingValue = "server") // ✅ FIX
public class VendingController {

    private static final Logger logger = LoggerFactory.getLogger(VendingController.class);

    @Autowired
    private com.example.vendingmm.service.server.SerialService service;

    @Autowired
    private com.example.vendingmm.service.LogService logService;

    @GetMapping("/logs")
    public java.util.List<String> getLogs() {
        return logService.getLogs();
    }

    /**
     * Vend endpoint - Dispenses product from vending machine
     *
     * @param sel    Selection number (coil number)
     * @param amount Amount in paise (e.g., 500 for Rs 5.00)
     * @return Response message
     */
    @GetMapping("/vend/{sel}/{amount}")
    public ResponseEntity<String> vend(@PathVariable int sel, @PathVariable int amount) {

        logger.info("API Request - Vend: sel={}, amount={}", sel, amount);

        // Input validation
        if (sel < 0 || sel > 999) {
            logger.warn("Invalid selection number: {}", sel);
            return ResponseEntity.badRequest()
                    .body("ERROR: Selection must be between 0 and 999");
        }

        if (amount < 0) {
            logger.warn("Invalid amount: {}", amount);
            return ResponseEntity.badRequest()
                    .body("ERROR: Amount must be positive");
        }

        try {
            String result = service.vend(sel, amount);

            if (result.startsWith("ERROR")) {
                return ResponseEntity
                        .status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(result);
            }

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            logger.error("Vend request failed", e);
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("ERROR: " + e.getMessage());
        }
    }

    /**
     * Health check endpoint
     *
     * @return System health status
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {

        boolean connected = service.isConnected();

        Map<String, Object> health = new HashMap<>();
        health.put("status", connected ? "UP" : "DOWN");
        health.put("service", "Vending Machine Controller");
        health.put("serialConnected", connected);

        HttpStatus status = connected
                ? HttpStatus.OK
                : HttpStatus.SERVICE_UNAVAILABLE;

        return ResponseEntity.status(status).body(health);
    }
}
