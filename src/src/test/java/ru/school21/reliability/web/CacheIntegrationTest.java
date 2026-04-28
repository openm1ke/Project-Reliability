package ru.school21.reliability.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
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

@ActiveProfiles({"dev-mode", "cache-test"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CacheIntegrationTest {

  @Autowired
  private TestRestTemplate restTemplate;

  @Test
  void shouldReturnCachedGameDetailsEvenWhenGameServiceStartsFailing() {
    ResponseEntity<List<GameDto>> firstResponse =
        restTemplate.exchange(
            "/api/v1/games/recommendations?userId=u-cache",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    ResponseEntity<List<GameDto>> secondResponse =
        restTemplate.exchange(
            "/api/v1/games/recommendations?userId=u-cache",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    List<GameDto> expected = List.of(new GameDto(303L, "Celeste", "Platformer", 2018));

    assertThat(firstResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(firstResponse.getBody()).containsExactlyElementsOf(expected);
    assertThat(secondResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(secondResponse.getBody()).containsExactlyElementsOf(expected);
  }
}
