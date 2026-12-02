// Local test launcher starting AwaMoney API wired to Testcontainers PostgreSQL.
package com.awamoney.api;

import org.springframework.boot.SpringApplication;

public class TestAwaMoneyApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(AwaMoneyApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
