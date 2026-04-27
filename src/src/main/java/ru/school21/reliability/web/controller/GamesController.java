package ru.school21.reliability.web.controller;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.school21.reliability.adapter.game.GameGateway;
import ru.school21.reliability.adapter.recommendation.RecommendationGateway;
import ru.school21.reliability.web.dto.GameDto;
import ru.school21.reliability.web.mapper.GameMapper;

/** REST controller for game recommendations. */
@RestController
@RequestMapping("/api/v1/games")
public class GamesController {

  private final RecommendationGateway recommendationGateway;
  private final GameGateway gameGateway;
  private final GameMapper gameMapper;

  /** Creates controller with required gateways and mapper. */
  public GamesController(
      RecommendationGateway recommendationGateway, GameGateway gameGateway, GameMapper gameMapper) {
    this.recommendationGateway = recommendationGateway;
    this.gameGateway = gameGateway;
    this.gameMapper = gameMapper;
  }

  /** Returns recommended games for the given user id. */
  @RateLimiter(name = "games-recommendations")
  @GetMapping("/recommendations")
  public List<GameDto> getRecommendedGames(@RequestParam String userId) {
    return recommendationGateway.findRecommendedGameIds(userId).stream()
        .map(gameGateway::findGameById)
        .map(gameMapper::toDto)
        .toList();
  }

  /** Endpoint for demonstrating unified error handling. */
  @GetMapping("/debug/fail")
  public void failForDemo() {
    throw new IllegalStateException("Simulated failure");
  }
}
