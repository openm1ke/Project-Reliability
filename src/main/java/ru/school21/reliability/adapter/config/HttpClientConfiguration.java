package ru.school21.reliability.adapter.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

/** Configures outbound HTTP client factory with explicit timeouts. */
@Configuration
@EnableConfigurationProperties({
  ExternalHttpClientProperties.class,
  FallbackRecommendationProperties.class
})
public class HttpClientConfiguration {

  @Bean(name = "externalClientHttpRequestFactory")
  ClientHttpRequestFactory externalClientHttpRequestFactory(
      ExternalHttpClientProperties properties) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(Math.toIntExact(properties.getConnectTimeout().toMillis()));
    factory.setReadTimeout(Math.toIntExact(properties.getReadTimeout().toMillis()));
    return factory;
  }
}
