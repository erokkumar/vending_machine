package com.example.vendingmm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Arrays;
import java.util.Map;

@SpringBootApplication
public class VendingmmApplication {

	public static void main(String[] args) {

		SpringApplication app = new SpringApplication(VendingmmApplication.class);

		// 🔥 Always SERVER MODE
		app.setDefaultProperties(Map.of(
				"vending.mode", "server"));

		System.out.println("🚀 Starting Vending Machine SERVER (Web + API)");

		app.run(args);
	}
}
