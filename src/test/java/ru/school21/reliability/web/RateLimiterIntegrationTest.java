package ru.school21.reliability.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles({"dev-mode", "rate-limit-test"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RateLimiterIntegrationTest {

  @Autowired
  private TestRestTemplate restTemplate;

  @Test
  void shouldProcessPartOfRequestsAndRejectTheRestWithTooManyRequests() {
    List<HttpStatusCode> statuses = new ArrayList<>();
    ResponseEntity<String> lastErrorResponse = null;

    for (int i = 0; i < 5; i++) {
      ResponseEntity<String> response =
          restTemplate.exchange(
              "/api/v1/games/recommendations?userId=u-42",
              HttpMethod.GET,
              null,
              String.class);
      statuses.add(response.getStatusCode());
      if (response.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS) {
        lastErrorResponse = response;
      }
    }

    long successCount = statuses.stream().filter(status -> status.value() == 200).count();
    long rateLimitCount = statuses.stream().filter(status -> status.value() == 429).count();

    assertThat(successCount).isEqualTo(2);
    assertThat(rateLimitCount).isEqualTo(3);
    assertThat(lastErrorResponse).isNotNull();
    assertThat(lastErrorResponse.getBody())
        .contains("\"status\":429")
        .contains("\"error\":\"Too Many Requests\"")
        .contains("\"message\":\"Too many requests. Please retry later.\"")
        .contains("\"timestamp\"")
        .doesNotContain("trace")
        .doesNotContain("exception")
        .doesNotContain("path");
  }
}
