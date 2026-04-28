package ru.school21.reliability.adapter.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Properties for recommendation fallback behavior. */
@ConfigurationProperties(prefix = "fallback.recommendation")
public class FallbackRecommendationProperties {

  private boolean enabled;
  private List<Long> defaultGameIds = new ArrayList<>();

  public boolean isEnabled() {
    return enabled;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public List<Long> getDefaultGameIds() {
    return defaultGameIds;
  }

  public void setDefaultGameIds(List<Long> defaultGameIds) {
    this.defaultGameIds = defaultGameIds;
  }
}
