package com.campost.dmp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;


@SpringBootApplication
@org.springframework.context.annotation.ComponentScan(basePackages = "com.campost.dmp")
public class DmpBackendApplication {

	public static void main(String[] args) {
		System.out.println("⚡ DMP Backend Application is starting..."); // <-- ton message
		SpringApplication.run(DmpBackendApplication.class, args);
		System.out.println("✅ DMP Backend Application started successfully!"); // <-- après le démarrage
	}

}






