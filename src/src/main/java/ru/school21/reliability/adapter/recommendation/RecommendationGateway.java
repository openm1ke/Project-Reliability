package ru.school21.reliability.adapter.recommendation;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.ClientHttpRequestFactory;
import ru.school21.reliability.adapter.recommendation.dto.RecommendationIdsResponse;

/** Gateway for recommendation service integration. */
@Component
public class RecommendationGateway {

  private final RestClient recommendationRestClient;

  public RecommendationGateway(
      RestClient.Builder builder,
      @Qualifier("externalClientHttpRequestFactory")
          ClientHttpRequestFactory externalClientHttpRequestFactory,
      @Value("${external.recommendation-service-base-url}") String baseUrl) {
    this.recommendationRestClient =
        builder.requestFactory(externalClientHttpRequestFactory).baseUrl(baseUrl).build();
  }

  /** Gets recommended game ids from external recommendation service. */
  @CircuitBreaker(name = "recommendation-service-cb")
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
}
