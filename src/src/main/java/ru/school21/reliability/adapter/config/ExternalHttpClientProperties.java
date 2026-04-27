package ru.school21.reliability.adapter.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** External HTTP client timeout properties. */
@ConfigurationProperties(prefix = "external.http")
public class ExternalHttpClientProperties {

  private Duration connectTimeout = Duration.ofSeconds(2);
  private Duration readTimeout = Duration.ofSeconds(1);

  public Duration getConnectTimeout() {
    return connectTimeout;
  }

  public void setConnectTimeout(Duration connectTimeout) {
    this.connectTimeout = connectTimeout;
  }

  public Duration getReadTimeout() {
    return readTimeout;
  }

  public void setReadTimeout(Duration readTimeout) {
    this.readTimeout = readTimeout;
  }
}
