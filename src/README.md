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

# Задание 1. Оптимальное использование памяти

## Вопросы тимлида и ответы

1. **Какие способы установки максимального размера heap существуют?**
   - Абсолютный размер: `-Xmx512m`, `-Xmx2g`.
   - Относительный размер от доступной памяти: `-XX:MaxRAMPercentage=70`.
   - Через переменные окружения (`JAVA_TOOL_OPTIONS`, `JAVA_OPTS`) или параметры запуска в orchestrator/systemd.

2. **Что лучше использовать — абсолютные или относительные значения?**
   - Для локальной разработки обычно удобнее абсолютные (`-Xmx512m`) — предсказуемо и просто проверить.
   - Для контейнеров и разного окружения обычно удобнее относительные (`MaxRAMPercentage`) — heap автоматически адаптируется к лимиту памяти контейнера.

3. **Как указать ограничение heap для Java процесса?**
   - В JVM аргументах при запуске: `-Xms256m -Xmx512m`.
   - В IntelliJ IDEA: `Run Configuration -> VM options`.

4. **Как проверить, что ограничение установлено?**
   - Проверить итоговые JVM flags: `java -Xms256m -Xmx512m -XX:+PrintFlagsFinal -version`.
   - Убедиться, что `MaxHeapSize` соответствует ожидаемому значению.
   - В процессе можно проверить через `jcmd <pid> VM.flags` или `jcmd <pid> GC.heap_info`.

## Сделано

1. Ограничение heap добавлено в сохранённую run configuration IDE:
   - `.idea/runConfigurations/Game_Recommendation_dev_mode.xml`
   - VM options: `-Xms256m -Xmx512m`
2. Конфигурация находится в репозитории (папка `.idea/runConfigurations` разрешена в `.gitignore`).
3. Ограничение проверено командой:
   - `java -Xms256m -Xmx512m -XX:+PrintFlagsFinal -version | rg "InitialHeapSize|MaxHeapSize"`
   - Ожидаемо: `InitialHeapSize = 268435456` (256 MiB), `MaxHeapSize = 536870912` (512 MiB).

## Какие флаги использовали, зачем и почему такие значения

1. `-Xms256m`
   - Что делает: задаёт стартовый размер heap (initial heap size).
   - Зачем нужен: JVM сразу получает фиксированный стартовый объём под кучу, не с нуля.
   - Почему `256m`: для локального сервиса этого достаточно, чтобы приложение стабильно стартовало и не делало лишние расширения heap на первых запросах.

2. `-Xmx512m`
   - Что делает: задаёт верхнюю границу heap (max heap size).
   - Зачем нужен: ограничивает аппетит процесса по памяти, чтобы Java-процесс не занял весь RAM.
   - Почему `512m`: для учебного Spring Boot сервиса хватает с запасом; при этом остаётся резерв памяти для ОС, IDE, браузера, Docker и других процессов.

3. Почему именно пара `256m/512m`
   - Есть разумный коридор между стартом и максимумом: heap может вырасти под нагрузкой, но не бесконтрольно.
   - Значения легко проверить и интерпретировать (256 MiB и 512 MiB в явном виде).
   - Это хороший дефолт для локальной разработки; для прод-окружения значения подбираются по профилированию и SLA.

## Как подробно проверить значения после запуска профиля

Предусловие: запущен профиль `Game Recommendation (dev-mode)` из IDEA.

1. Найти PID процесса приложения:
   - `jcmd -l | rg GameRecommendationServiceApplication`
   - В начале строки будет PID, например `12345`.

2. Проверить установленные флаги JVM на уже запущенном процессе:
   - `jcmd 12345 VM.flags | rg "InitialHeapSize|MaxHeapSize|MaxRAMPercentage"`
   - Для нашей настройки ожидаем:
     - `InitialHeapSize=268435456` (256 MiB)
     - `MaxHeapSize=536870912` (512 MiB)

3. Проверить текущее использование heap:
   - `jcmd 12345 GC.heap_info`
   - Смотрим, сколько heap сейчас занято (`used`) и сколько выделено (`committed`), при этом максимум не должен выходить за `MaxHeapSize`.

4. Проверить память процесса на уровне ОС:
   - `ps -o pid,%cpu,%mem,rss,vsz,etime,command -p 12345`
   - `rss` — фактическая резидентная память процесса в RAM.
   - Важно: `rss` обычно больше heap, потому что включает не только heap (metaspace, стеки потоков, code cache, direct buffers и т.д.).

5. Автоматическая проверка нашим скриптом:
   - Запуск:
     - `scripts/monitor-jvm-memory.sh`
   - Скрипт сам найдёт PID и выведет:
     - OS-метрики (`rss/vsz`)
     - heap flags (`InitialHeapSize/MaxHeapSize`)
     - `GC.heap_info`

## Как интерпретировать результаты проверки

1. Что считаем нормой:
   - `MaxHeapSize` соответствует заданному лимиту (для нас 512 MiB).
   - После прогрева сервиса `used` в `GC.heap_info` колеблется в диапазоне, а не растёт бесконечно.
   - При одинаковой нагрузке `RSS` не показывает постоянный восходящий тренд.

2. Что считаем проблемой:
   - `MaxHeapSize` отличается от ожидаемого значения из run configuration.
   - `used` в heap растёт от запроса к запросу без возврата после GC.
   - `RSS` стабильно растёт на длительном одинаковом сценарии (признак утечки в heap или off-heap).

## Почему RSS обычно больше, чем heap

`RSS` процесса включает не только Java heap. В него также входят:
- metaspace (метаданные классов),
- стеки потоков,
- code cache (JIT-компиляция),
- direct/off-heap буферы,
- нативные библиотеки и служебная память JVM.

Поэтому сравнивать нужно так:
- лимит heap — по `VM.flags`,
- фактический heap — по `GC.heap_info`,
- общий след процесса в RAM — по `RSS` (`ps/top`).
