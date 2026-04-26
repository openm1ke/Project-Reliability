# Задание 0. Тестовый бизнес-сервис

## Требования

1. Создать Spring Boot проект: Gradle, Kotlin DSL, JDK 21.
2. Разделить код по пакетам `web` и `adapter`.
3. Реализовать REST endpoint выдачи рекомендованных игр.
4. Реализовать вызов recommendation-сервиса (получение списка `gameId`).
5. Реализовать вызов game-сервиса (получение деталей игры по `id`).
6. Реализовать в контроллере сборку ответа API: вызовы внешних сервисов и маппинг DTO.
7. Поднять заглушки внешних сервисов под профилем `dev-mode`.
8. Добавить интеграционный тест успешного вызова endpoint.

## Сделано

1. Создан проект Spring Boot на Gradle (Kotlin DSL), Java 21.
2. Организована структура `web` + `adapter`, логика реализована в стиле Transaction Script.
3. Реализован endpoint `GET /api/v1/games/recommendations?userId=...`:
   - `src/main/java/ru/school21/reliability/web/controller/GamesController.java`
4. Реализован gateway внешнего recommendation-сервиса:
   - `src/main/java/ru/school21/reliability/adapter/recommendation/RecommendationGateway.java`
5. Реализован gateway внешнего game-сервиса:
   - `src/main/java/ru/school21/reliability/adapter/game/GameGateway.java`
6. Реализован маппинг DTO в отдельном `GameMapper`:
   - `src/main/java/ru/school21/reliability/web/mapper/GameMapper.java`
7. Настроены DEV-MODE заглушки на WireMock:
   - `src/main/java/ru/school21/reliability/adapter/config/DevModeStubConfiguration.java`
   - `src/main/resources/application-dev-mode.yml`
8. Добавлен интеграционный тест успешного сценария:
   - `src/test/java/ru/school21/reliability/web/GamesControllerIntegrationTest.java`
9. Проверка выполнена: `./gradlew test` — `BUILD SUCCESSFUL`.
10. Настроены REST-запросы для IntelliJ HTTP Client:
   - значения по умолчанию через `shared` в `rest/http-client.env.json`;
   - отдельный режим `dev-mode` для явной проверки профиля.
