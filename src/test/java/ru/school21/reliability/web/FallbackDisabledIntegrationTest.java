package ru.school21.reliability.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles({"dev-mode", "fallback-disabled-test"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FallbackDisabledIntegrationTest {

  @Autowired
  private TestRestTemplate restTemplate;

  @Test
  void shouldReturnServerErrorWhenFallbackIsDisabled() {
    ResponseEntity<Map<String, Object>> response =
        restTemplate.exchange(
            "/api/v1/games/recommendations?userId=u-cb-fail",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    assertThat(response.getBody())
        .containsEntry("status", 500)
        .containsEntry("error", "Internal Server Error")
        .containsEntry("message", "Unexpected server error. Please try again later.")
        .containsKey("timestamp")
        .doesNotContainKeys("trace", "exception", "path");
  }
}
