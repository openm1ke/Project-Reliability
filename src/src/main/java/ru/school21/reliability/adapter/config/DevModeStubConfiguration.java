package ru.school21.reliability.adapter.config;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** WireMock stubs for local development profile. */
@Profile("dev-mode")
@Configuration
public class DevModeStubConfiguration {

  private static final String RECOMMENDATIONS_PATH = "/recommendations";
  private static final String USER_ID_PARAM = "userId";

  private final int recommendationPort;
  private final int gamePort;

  public DevModeStubConfiguration(
      @Value("${stub.recommendation.port}") int recommendationPort,
      @Value("${stub.game.port}") int gamePort) {
    this.recommendationPort = recommendationPort;
    this.gamePort = gamePort;
  }

  @Bean(destroyMethod = "stop")
  WireMockServer recommendationStubServer() {
    WireMockServer server = new WireMockServer(recommendationPort);
    server.start();
    configureRecommendationStubs(server);
    return server;
  }

  @Bean(destroyMethod = "stop")
  WireMockServer gameStubServer() {
    WireMockServer server = new WireMockServer(gamePort);
    server.start();
    configureGameStubs(server);
    return server;
  }

  private void configureRecommendationStubs(WireMockServer server) {
    server.stubFor(
        get(urlPathEqualTo(RECOMMENDATIONS_PATH))
            .withQueryParam(USER_ID_PARAM, equalTo("u-42"))
            .atPriority(1)
            .willReturn(
                okJson(
                    """
                    {
                      "gameIds": [101, 202]
                    }
                    """)));

    server.stubFor(
        get(urlPathEqualTo(RECOMMENDATIONS_PATH))
            .withQueryParam(USER_ID_PARAM, equalTo("u-timeout"))
            .atPriority(2)
            .willReturn(
                aResponse()
                    .withStatus(200)
                    .withHeader("Content-Type", "application/json")
                    .withFixedDelay(1200)
                    .withBody(
                        """
                        {
                          "gameIds": [101]
                        }
                        """)));

    server.stubFor(
        get(urlPathEqualTo(RECOMMENDATIONS_PATH))
            .withQueryParam(USER_ID_PARAM, equalTo("u-cb-fail"))
            .atPriority(3)
            .willReturn(aResponse().withStatus(500)));

    server.stubFor(
        get(urlPathEqualTo(RECOMMENDATIONS_PATH))
            .withQueryParam(USER_ID_PARAM, equalTo("u-cache"))
            .atPriority(4)
            .willReturn(
                okJson(
                    """
                    {
                      "gameIds": [303]
                    }
                    """)));

    String retryScenario = "recommendation-retry-scenario";
    server.stubFor(
        get(urlPathEqualTo(RECOMMENDATIONS_PATH))
            .withQueryParam(USER_ID_PARAM, equalTo("u-retry"))
            .inScenario(retryScenario)
            .whenScenarioStateIs(Scenario.STARTED)
            .willSetStateTo("second-fail")
            .atPriority(5)
            .willReturn(aResponse().withStatus(500)));

    server.stubFor(
        get(urlPathEqualTo(RECOMMENDATIONS_PATH))
            .withQueryParam(USER_ID_PARAM, equalTo("u-retry"))
            .inScenario(retryScenario)
            .whenScenarioStateIs("second-fail")
            .willSetStateTo("success")
            .atPriority(5)
            .willReturn(aResponse().withStatus(500)));

    server.stubFor(
        get(urlPathEqualTo(RECOMMENDATIONS_PATH))
            .withQueryParam(USER_ID_PARAM, equalTo("u-retry"))
            .inScenario(retryScenario)
            .whenScenarioStateIs("success")
            .atPriority(5)
            .willReturn(
                okJson(
                    """
                    {
                      "gameIds": [101]
                    }
                    """)));

    server.stubFor(
        get(urlPathEqualTo(RECOMMENDATIONS_PATH))
            .withQueryParam(USER_ID_PARAM, matching(".*"))
            .atPriority(10)
            .willReturn(
                okJson(
                    """
                    {
                      "gameIds": [101]
                    }
                    """)));
  }

  private void configureGameStubs(WireMockServer server) {
    server.stubFor(
        get(urlPathEqualTo("/games/101"))
            .willReturn(
                okJson(
                    """
                    {
                      "id": 101,
                      "title": "Portal 2",
                      "genre": "Puzzle",
                      "releaseYear": 2011
                    }
                    """)));

    server.stubFor(
        get(urlPathEqualTo("/games/202"))
            .willReturn(
                okJson(
                    """
                    {
                      "id": 202,
                      "title": "Hades",
                      "genre": "Roguelike",
                      "releaseYear": 2020
                    }
                    """)));

    server.stubFor(
        get(urlPathEqualTo("/games/404")).willReturn(aResponse().withStatus(404)));

    String gameCacheScenario = "game-details-cache-scenario";
    server.stubFor(
        get(urlPathEqualTo("/games/303"))
            .inScenario(gameCacheScenario)
            .whenScenarioStateIs(Scenario.STARTED)
            .willSetStateTo("failed-after-success")
            .willReturn(
                okJson(
                    """
                    {
                      "id": 303,
                      "title": "Celeste",
                      "genre": "Platformer",
                      "releaseYear": 2018
                    }
                    """)));

    server.stubFor(
        get(urlPathEqualTo("/games/303"))
            .inScenario(gameCacheScenario)
            .whenScenarioStateIs("failed-after-success")
            .willReturn(aResponse().withStatus(500)));
  }
}
