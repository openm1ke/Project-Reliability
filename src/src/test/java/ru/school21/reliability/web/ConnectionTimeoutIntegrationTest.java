package ru.school21.reliability.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import java.net.SocketTimeoutException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConnectionTimeoutIntegrationTest {

  @Autowired
  private TestRestTemplate restTemplate;

  @MockitoBean(name = "externalClientHttpRequestFactory")
  private ClientHttpRequestFactory requestFactory;

  @Test
  void shouldReturnGatewayTimeoutWhenUpstreamConnectionTimesOut() throws Exception {
    given(requestFactory.createRequest(any(), any()))
        .willThrow(
            new ResourceAccessException(
                "connect timed out", new SocketTimeoutException("connect timed out")));

    ResponseEntity<Map<String, Object>> response =
        restTemplate.exchange(
            "/api/v1/games/recommendations?userId=u-42",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
    assertThat(response.getBody())
        .containsEntry("status", 504)
        .containsEntry("error", "Gateway Timeout")
        .containsEntry("message", "Upstream service timeout. Please try again later.")
        .containsKey("timestamp")
        .doesNotContainKeys("trace", "exception", "path");
  }
}
