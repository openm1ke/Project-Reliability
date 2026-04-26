package ru.school21.reliability.adapter.recommendation.dto;

import java.util.List;

/** External recommendation service response with game ids. */
public record RecommendationIdsResponse(List<Long> gameIds) {
}
