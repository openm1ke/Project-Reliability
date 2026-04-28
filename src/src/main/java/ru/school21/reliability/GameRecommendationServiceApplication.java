package ru.school21.reliability;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.retry.annotation.EnableRetry;

/** Entry point for the game recommendation service. */
@EnableRetry
@SpringBootApplication
public class GameRecommendationServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(GameRecommendationServiceApplication.class, args);
  }
}
