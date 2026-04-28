package ru.school21.reliability.web;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import ru.school21.reliability.web.dto.GameDto;

@ActiveProfiles({"dev-mode", "retry-test"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RetryIntegrationTest {

  @Autowired
  private TestRestTemplate restTemplate;

  @Autowired
  @Qualifier("recommendationStubServer")
  private WireMockServer recommendationStubServer;

  @Test
  void shouldReturnSuccessfulResponseOnThirdAttempt() {
    recommendationStubServer.resetRequests();

    ResponseEntity<List<GameDto>> response =
        restTemplate.exchange(
            "/api/v1/games/recommendations?userId=u-retry",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody())
        .containsExactly(new GameDto(101L, "Portal 2", "Puzzle", 2011));
    assertThat(
            recommendationStubServer.countRequestsMatching(
                getRequestedFor(urlPathEqualTo("/recommendations"))
                    .withQueryParam("userId", equalTo("u-retry"))
                    .build())
                .getCount())
        .isEqualTo(3);
  }
}
