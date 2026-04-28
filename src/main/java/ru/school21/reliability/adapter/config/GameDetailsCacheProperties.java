package ru.school21.reliability.adapter.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Properties for local cache storing game details responses. */
@ConfigurationProperties(prefix = "cache.game-details")
public class GameDetailsCacheProperties {

  private Duration ttl = Duration.ofMinutes(5);
  private long maximumSize = 1000;

  public Duration getTtl() {
    return ttl;
  }

  public void setTtl(Duration ttl) {
    this.ttl = ttl;
  }

  public long getMaximumSize() {
    return maximumSize;
  }

  public void setMaximumSize(long maximumSize) {
    this.maximumSize = maximumSize;
  }
}
