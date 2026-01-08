package com.example.vendingmm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class VendingmmApplication {

	public static void main(String[] args) {
		// Launch Spring Boot Server (for Pi deployment)
		if (args.length > 0 && args[0].equals("--server")) {
			SpringApplication.run(VendingmmApplication.class, args);
		}
		// Launch GUI (for local control)
		else {
			// Start GUI
			javax.swing.SwingUtilities.invokeLater(() -> {
				try {
					javax.swing.UIManager.setLookAndFeel(
							javax.swing.UIManager.getSystemLookAndFeelClassName());
				} catch (Exception e) {
					e.printStackTrace();
				}
				new com.example.vendingmm.gui.VendingGUI().setVisible(true);
			});
		}
	}

}
