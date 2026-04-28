package ru.school21.reliability.adapter.recommendation;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import ru.school21.reliability.adapter.config.FallbackRecommendationProperties;
import ru.school21.reliability.adapter.recommendation.dto.RecommendationIdsResponse;

/** Gateway for recommendation service integration. */
@Component
public class RecommendationGateway {

  private final RestClient recommendationRestClient;
  private final FallbackRecommendationProperties fallbackProperties;

  /** Creates gateway with external client and fallback settings. */
  public RecommendationGateway(
      RestClient.Builder builder,
      @Qualifier("externalClientHttpRequestFactory")
          ClientHttpRequestFactory externalClientHttpRequestFactory,
      FallbackRecommendationProperties fallbackProperties,
      @Value("${external.recommendation-service-base-url}") String baseUrl) {
    this.recommendationRestClient =
        builder.requestFactory(externalClientHttpRequestFactory).baseUrl(baseUrl).build();
    this.fallbackProperties = fallbackProperties;
  }

  /** Gets recommended game ids from external recommendation service. */
  @CircuitBreaker(name = "recommendation-service-cb", fallbackMethod = "fallbackRecommendations")
  @Retryable(
      retryFor = {
        ResourceAccessException.class,
        HttpServerErrorException.class,
        HttpClientErrorException.TooManyRequests.class
      },
      maxAttemptsExpression = "${retry.recommendation.max-attempts}",
      backoff =
          @Backoff(
              delayExpression = "${retry.recommendation.delay-ms}",
              multiplierExpression = "${retry.recommendation.multiplier}"))
  public List<Long> findRecommendedGameIds(String userId) {
    RecommendationIdsResponse response =
        recommendationRestClient.get()
            .uri(
                uriBuilder ->
                    uriBuilder.path("/recommendations")
                        .queryParam("userId", userId)
                        .build())
            .retrieve()
            .body(RecommendationIdsResponse.class);

    return response == null ? List.of() : response.gameIds();
  }

  /** Fallback method invoked by Resilience4j CircuitBreaker via AOP on upstream failures. */
  public List<Long> fallbackRecommendations(String userId, Throwable throwable) throws Throwable {
    if (fallbackProperties.isEnabled()) {
      return fallbackProperties.getDefaultGameIds();
    }
    throw throwable;
  }
}
