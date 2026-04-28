package ru.school21.reliability.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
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
import ru.school21.reliability.web.dto.GameDto;

@ActiveProfiles({"dev-mode", "games-test"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GamesControllerIntegrationTest {

  @Autowired
  private TestRestTemplate restTemplate;

  @Test
  void shouldReturnRecommendedGamesFromStubServices() {
    ResponseEntity<List<GameDto>> response =
        restTemplate.exchange(
            "/api/v1/games/recommendations?userId=u-42",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody())
        .containsExactly(
            new GameDto(101L, "Portal 2", "Puzzle", 2011),
            new GameDto(202L, "Hades", "Roguelike", 2020));
  }

  @Test
  void shouldReturnUnifiedErrorResponseWithoutInternalDetails() {
    ResponseEntity<Map<String, Object>> response =
        restTemplate.exchange(
            "/api/v1/games/debug/fail",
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

  @Test
  void shouldReturnGatewayTimeoutWhenUpstreamIsSlow() {
    ResponseEntity<Map<String, Object>> response =
        restTemplate.exchange(
            "/api/v1/games/recommendations?userId=u-timeout",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
    assertThat(response.getBody())
        .containsEntry("status", 504)
        .containsEntry("error", "Gateway Timeout")
        .containsEntry("message", "Upstream service timeout. Please try again later.")
        .containsKey("timestamp")
        .doesNotContainKeys("trace", "exception", "path");
  }
}
