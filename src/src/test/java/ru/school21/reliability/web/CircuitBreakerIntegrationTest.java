package ru.school21.reliability.web;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles({"dev-mode", "circuit-breaker-test"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CircuitBreakerIntegrationTest {
  private static final int TOTAL_REQUESTS = 6;
  private static final int RETRY_MAX_ATTEMPTS = 3;

  @Autowired
  private TestRestTemplate restTemplate;

  @Autowired
  @Qualifier("recommendationStubServer")
  private WireMockServer recommendationStubServer;

  @Test
  void shouldOpenCircuitBreakerAndStopSendingRequestsToRecommendationService() {
    recommendationStubServer.resetRequests();

    List<HttpStatusCode> statuses = new ArrayList<>();
    for (int i = 0; i < TOTAL_REQUESTS; i++) {
      ResponseEntity<String> response =
          restTemplate.exchange(
              "/api/v1/games/recommendations?userId=u-cb-fail",
              HttpMethod.GET,
              null,
              String.class);
      statuses.add(response.getStatusCode());
    }

    long internalServerErrors = statuses.stream().filter(status -> status.value() == 500).count();
    long serviceUnavailable = statuses.stream().filter(status -> status.value() == 503).count();
    int recommendationCallCount =
        recommendationStubServer.countRequestsMatching(
                getRequestedFor(urlPathEqualTo("/recommendations"))
                    .withQueryParam("userId", equalTo("u-cb-fail"))
                    .build())
            .getCount();
    int maxCallsWithoutCircuitBreaker = TOTAL_REQUESTS * RETRY_MAX_ATTEMPTS;

    assertThat(internalServerErrors).isPositive();
    assertThat(serviceUnavailable).isPositive();
    assertThat(recommendationCallCount).isLessThan(maxCallsWithoutCircuitBreaker);
  }
}
