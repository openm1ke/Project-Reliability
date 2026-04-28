package ru.school21.reliability.adapter.game;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import ru.school21.reliability.adapter.game.dto.GameDetailsResponse;

/** Gateway for game service integration. */
@Component
public class GameGateway {

  private final RestClient gameRestClient;

  public GameGateway(
      RestClient.Builder builder,
      @Qualifier("externalClientHttpRequestFactory")
          ClientHttpRequestFactory externalClientHttpRequestFactory,
      @Value("${external.game-service-base-url}") String baseUrl) {
    this.gameRestClient =
        builder.requestFactory(externalClientHttpRequestFactory).baseUrl(baseUrl).build();
  }

  /** Gets game details by id from external game service. */
  @Cacheable(cacheNames = "gameDetails", key = "#gameId")
  public GameDetailsResponse findGameById(long gameId) {
    return gameRestClient.get()
        .uri(uriBuilder -> uriBuilder.path("/games/{id}").build(gameId))
        .retrieve()
        .body(GameDetailsResponse.class);
  }
}
