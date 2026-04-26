package ru.school21.reliability.adapter.recommendation;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import ru.school21.reliability.adapter.recommendation.dto.RecommendationIdsResponse;

/** Gateway for recommendation service integration. */
@Component
public class RecommendationGateway {

  private final RestClient recommendationRestClient;

  public RecommendationGateway(
      RestClient.Builder builder,
      @Value("${external.recommendation-service-base-url}") String baseUrl) {
    this.recommendationRestClient = builder.baseUrl(baseUrl).build();
  }

  /** Gets recommended game ids from external recommendation service. */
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
