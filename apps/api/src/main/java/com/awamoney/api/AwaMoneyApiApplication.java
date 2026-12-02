// Main Spring Boot entrypoint for the AwaMoney modular monolith API.
package com.awamoney.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AwaMoneyApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(AwaMoneyApiApplication.class, args);
	}

}
