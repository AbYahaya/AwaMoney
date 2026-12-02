// Smoke integration test verifying full Spring Boot context boot and Flyway migrations.
package com.awamoney.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AwaMoneyApiApplicationTests {

	@Test
	void contextLoads() {
	}

}
