package com.example.vendingmm;

import com.example.vendingmm.service.AutoVender;

public class VendingTestApp {
    public static void main(String[] args) {
        // 1. Configure the correct port name for your VMC
        String portName = "COM3"; // <<< CHANGE THIS to your actual port (e.g., "ttyACM0" on Linux)

        // 2. Define the selection and amount
        // Example: Selection 1, Amount 500 (assuming amount is in cents/paise)
        int selectionToVend = 1;
        int amountPaid = 500;

        AutoVender vender = new AutoVender();
        boolean portOpened = false;

        try {
            portOpened = vender.openPort(portName);

            if (portOpened) {
                // Call the vend function
                vender.vendSelectionOnce(selectionToVend, amountPaid);
            }
        } catch (Exception e) {
            System.err.println("A critical error occurred during the vending process:");
            e.printStackTrace();
        } finally {
            // Always ensure the port is closed
            if (portOpened) {
                vender.closePort();
            }
        }
    }
}