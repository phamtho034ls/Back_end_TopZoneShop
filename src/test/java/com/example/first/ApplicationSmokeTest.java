package com.example.first;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Import(TestcontainersConfig.class)
class ApplicationSmokeTest {

	@Autowired
	TestRestTemplate http;

	@Test
	void healthIsUp() {
		var res = http.getForEntity("/actuator/health", String.class);
		assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(res.getBody()).contains("\"status\":\"UP\"");
	}

	@Test
	void unknownPathIsDenied() {
		assertThat(http.getForEntity("/users/list", String.class).getStatusCode().value()).isIn(401, 403);
	}
}
