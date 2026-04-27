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

# Задание 2. Пул потоков

## Вопросы тимлида и ответы

1. **Для чего нужен пул потоков? Чем он лучше простого создания потоков по необходимости?**
   - Пул потоков ограничивает параллелизм и переиспользует потоки.
   - Это снижает накладные расходы на постоянное создание/удаление потоков.
   - Пул защищает приложение от ситуации, когда при всплеске нагрузки создаётся слишком много потоков и сервер деградирует по CPU/памяти.

2. **Как настроить число потоков, обрабатывающих входящие запросы, в Tomcat?**
   - Через настройки Spring Boot:
     - `server.tomcat.threads.max` — максимум рабочих потоков;
     - `server.tomcat.threads.min-spare` — минимальное число подготовленных потоков.

3. **Что происходит с потоками, когда нет входящих запросов?**
   - Потоки из пула простаивают и переиспользуются для следующих запросов.
   - Tomcat держит минимум `min-spare`, остальные могут не создаваться или быть освобождены.

4. **Что происходит с потоками, когда число входящих запросов превышает число потоков в пуле?**
   - Лишние запросы ждут в очереди входящих соединений (`accept-count`).
   - Когда очередь заполнена, новые подключения начинают отклоняться/фейлиться.

5. **Как выяснить оптимальное число потоков? Какие факторы на это влияют?**
   - Подбирается нагрузочным тестом под конкретный сервис.
   - Факторы: число CPU ядер, доля блокирующих операций (I/O), средняя латентность внешних вызовов, целевой SLA по времени ответа и допустимый уровень ошибок.

## Сделано

1. Настроены ограничения пула Tomcat в отдельном профиле `load-test`:
   - `server.tomcat.threads.max=20`
   - `server.tomcat.threads.min-spare=5`
   - `server.tomcat.accept-count=30`
   - файл: `src/main/resources/application-load-test.yml`
   - для запуска используем оба профиля одновременно:
     - `SPRING_PROFILES_ACTIVE=dev-mode,load-test`
   - профиль `load-test` используется для нагрузочной проверки
2. Добавлена утилита локального нагрузочного теста ApacheBench (`ab`) и сохранена конфигурация запуска в проекте:
   - `scripts/load-test-ab.sh`
   - По умолчанию: `REQUESTS=5000`, `CONCURRENCY=120`, `SAMPLE_INTERVAL_SEC=0.05`.
   - В нашем окружении `ab` уже установлен системно (`/usr/sbin/ab`), поэтому отдельная зависимость в Gradle не добавлялась.
3. Для проверки поднимаем приложение и запускаем:
   - `scripts/load-test-ab.sh`
   - при необходимости переопределяем параметры через env:
     - `REQUESTS=3000 CONCURRENCY=200 SAMPLE_INTERVAL_SEC=0.05 scripts/load-test-ab.sh`
   - скрипт автоматически проверяет лимит пула и печатает:
     - `MAX_HTTP_THREADS_OBSERVED`
     - `THREAD_LIMIT_CHECK: PASS/FAIL`
4. Практическая проверка выполнена:
   - под нагрузкой `REQUESTS=1500`, `CONCURRENCY=120`
   - зафиксировано `MAX_HTTP_THREADS_OBSERVED=20`
   - `Complete requests: 1500`, `Failed requests: 0`

## Что делают добавленные параметры Tomcat

1. `server.tomcat.threads.max=20`
   - Максимальное число рабочих потоков Tomcat (`http-nio-8080-exec-*`), которые одновременно обрабатывают запросы.
   - Когда заняты все 20 потоков, новые запросы сразу не исполняются потоками и переходят в ожидание (очередь подключения).

2. `server.tomcat.threads.min-spare=5`
   - Минимальное число «запасных» (готовых к работе) потоков, которые Tomcat старается держать в пуле даже при низкой нагрузке.
   - Уменьшает задержку на первый всплеск запросов, так как часть потоков уже подготовлена.

3. `server.tomcat.accept-count=30`
   - Размер очереди входящих подключений, когда все рабочие потоки уже заняты.
   - Пока очередь не заполнена, подключения ждут освобождения потока.
   - Когда очередь заполнена, новые подключения начинают отклоняться на уровне сервера/сокета.

## Что это за утилита `ab` и как установить

`ab` (ApacheBench) — консольная утилита для простого нагрузочного теста HTTP endpoint-ов.

1. Откуда взялась у нас:
   - В текущей системе уже была установлена и доступна в PATH:
   - `which ab` -> `/usr/sbin/ab`

2. Как установить на других машинах:
   - macOS (Homebrew): `brew install httpd`
   - Ubuntu/Debian: `sudo apt install apache2-utils`
   - RHEL/CentOS/Fedora: `sudo dnf install httpd-tools` (или `yum install httpd-tools`)

3. Как проверить установку:
   - `ab -V`
   - `which ab`

## Вариант проверки в проекте

Используем только вариант через ApacheBench и скрипт:
- `scripts/load-test-ab.sh`
- приложение запускаем отдельным профилем `load-test`:
  - IntelliJ Run Configuration: `Game Recommendation (load-test)` (в ней задано `dev-mode,load-test`)
  - либо из терминала: `./gradlew bootRun --args='--spring.profiles.active=dev-mode,load-test'`

## Как убедиться, что ограничение по числу потоков работает

1. Запустить приложение с активными профилями `dev-mode,load-test`.
2. Дать нагрузку: `scripts/load-test-ab.sh`.
3. Во время нагрузки проверить количество рабочих потоков Tomcat:
   - `jcmd -l | rg GameRecommendationServiceApplication`
   - `jcmd <pid> Thread.print | rg -o "http-nio-8080-exec-[0-9]+" | sort -u | wc -l`
4. Ожидаемо:
   - количество `http-nio-8080-exec-*` не выходит за установленный `max` (20);
   - при перегрузе часть запросов будет ждать в очереди, а после заполнения очереди часть запросов может завершаться с ошибкой.

# Задание 3. Обработка ошибок

## Вопросы тимлида и ответы

1. **Почему потребитель нашего API не должен видеть имя исключения и stacktrace?**
   - Это раскрывает внутреннюю реализацию сервиса (классы, пакеты, детали библиотек), что повышает риски безопасности.
   - Для клиента stacktrace бесполезен: он не помогает корректно обработать ошибку на стороне потребителя.
   - Технические детали делают API непредсказуемым: формат ошибки зависит от конкретного исключения, а не от контракта API.

2. **Как мы можем передать информацию об ошибке, возникшей при обработке запроса к нашему API, потребителю?**
   - Возвращать стандартизированный JSON-ответ ошибки с фиксированным набором полей, например:
     - `timestamp`, `status`, `error`, `message`.
   - Использовать корректный HTTP статус (`4xx/5xx`) и безопасное, понятное клиенту сообщение.
   - Логи с подробностями и stacktrace оставлять на сервере, а не в ответе клиенту.

3. **Какие средства для обработки ошибок предоставляет Spring Framework?**
   - `@ExceptionHandler` в контроллере или в `@RestControllerAdvice` для централизованной обработки.
   - `ResponseStatusException` и `@ResponseStatus` для явного управления HTTP-статусами.
   - Базовые механизмы Spring Boot (`BasicErrorController`), которые можно переопределить своим обработчиком.

## Сделано

1. Добавлен демонстрационный endpoint, который выбрасывает исключение:
   - `GET /api/v1/games/debug/fail`
   - файл: `src/main/java/ru/school21/reliability/web/controller/GamesController.java`
2. Реализован единый формат ошибок API:
   - `ApiErrorResponse` (DTO ошибки): `src/main/java/ru/school21/reliability/web/error/ApiErrorResponse.java`
   - `GlobalExceptionHandler` (`@RestControllerAdvice`): `src/main/java/ru/school21/reliability/web/error/GlobalExceptionHandler.java`
3. Исключено раскрытие внутренних деталей сервиса в ответе клиенту:
   - вместо stacktrace/имени исключения возвращается безопасное сообщение:
     - `"Unexpected server error. Please try again later."`
4. Интеграционный тест расширен и проверяет оба сценария:
   - успешный вызов `/api/v1/games/recommendations`
   - ошибочный вызов `/api/v1/games/debug/fail` с проверкой единого формата ошибки и отсутствия `trace/exception/path`
   - файл: `src/test/java/ru/school21/reliability/web/GamesControllerIntegrationTest.java`

# Задание 4. Timeouts

## Вопросы тимлида и ответы

1. **Чем отличается connection timeout от request timeout?**
   - `connection timeout` ограничивает время установления TCP-соединения до внешнего сервиса.
   - `request timeout` (read/response timeout) ограничивает ожидание ответа после отправки запроса.

2. **К чему может привести ситуация, когда таймаут очень большой или не ограничен?**
   - Потоки и сокеты будут долго заняты зависшими запросами.
   - Под нагрузкой это ведет к росту очередей, деградации latency и отказам для новых клиентов.
   - Усложняется восстановление после проблем во внешнем сервисе.

3. **Как настроить таймауты для выбранного ранее http client?**
   - Для `RestClient` через `ClientHttpRequestFactory`:
     - `connectTimeout`
     - `readTimeout`
   - Значения читаются из `application.yml`, чтобы менять их без правки кода.

4. **Можно ли настроить таймаут для endpoint? Где лучше сделать — в самом сервисе или на прокси?**
   - Можно и там, и там.
   - В сервисе: ближе к бизнес-логике и внешним вызовам, лучше контроль зависимостей.
   - На прокси: централизованная защита периметра.
   - Практично использовать оба уровня: внутренние таймауты короче, чем внешние на прокси.

5. **Как должны соотноситься таймаут входящего запроса и таймауты исходящих запросов к поставщикам?**
   - Исходящие таймауты должны быть меньше входящего budget.
   - Иначе сервис может не успеть вернуть клиенту контролируемую ошибку в срок.

6. **Как определить оптимальную величину таймаута?**
   - По метрикам latency (например, p95/p99), SLA и результатам нагрузочных тестов.
   - Таймаут выбирают как компромисс между устойчивостью и долей ложных timeout.
   - Значение нужно периодически пересматривать по прод-метрикам.

## Короткий конспект: SLA, метрики и таймауты

1. **Что такое SLA**
   - SLA — это целевой уровень сервиса (например: `99%` запросов быстрее `800ms`, ошибок не более `1%`).
   - Для endpoint это общий бюджет времени на весь путь обработки запроса.

2. **Какие метрики смотреть**
   - `Latency p50/p95/p99`: насколько быстро отвечает сервис и есть ли «тяжелый хвост».
   - `Error rate`: доля ошибок, особенно `5xx` и отдельно `504`.
   - `RPS/throughput`: сколько запросов в секунду приходит.
   - `Saturation`: загрузка потоков, очередей, CPU, памяти.

3. **Как читать percentiles**
   - `p95 = 400ms` означает: 95% запросов завершились быстрее 400ms.
   - `p99` обычно показывает редкие, но самые болезненные задержки.

4. **Зачем тут таймауты**
   - Таймаут ограничивает время ожидания зависшего внешнего сервиса.
   - Это защищает потоки/сокеты от «вечной» блокировки и снижает каскадные деградации.
   - При timeout клиент получает предсказуемый ответ (`504`), а не хаотичную задержку/падение.

5. **Практическое правило настройки**
   - Таймауты внешних вызовов должны быть меньше входящего SLA-budget вашего endpoint.
   - Пример: если общий SLA endpoint `800ms`, то суммарно на внешние вызовы нужно закладывать меньше `800ms` и оставлять запас на внутреннюю обработку.

## Сделано

1. Явно настроены `connection timeout` и `request/read timeout` для внешних вызовов `RestClient`:
   - `src/main/java/ru/school21/reliability/adapter/config/ExternalHttpClientProperties.java`
   - `src/main/java/ru/school21/reliability/adapter/config/HttpClientConfiguration.java`
   - `src/main/java/ru/school21/reliability/adapter/recommendation/RecommendationGateway.java`
   - `src/main/java/ru/school21/reliability/adapter/game/GameGateway.java`
2. Таймауты вынесены в конфигурацию Spring Boot:
   - `src/main/resources/application.yml`
   - `src/main/resources/application-dev-mode.yml`
3. Сэмулирован долгий ответ внешнего recommendation-сервиса:
   - для `userId=u-timeout` добавлен фиксированный delay в WireMock stub
   - `src/main/java/ru/school21/reliability/adapter/config/DevModeStubConfiguration.java`
4. Ошибка timeout пробрасывается клиенту в едином формате, как в задании 3:
   - `504 Gateway Timeout`
   - сообщение: `"Upstream service timeout. Please try again later."`
   - `src/main/java/ru/school21/reliability/web/error/GlobalExceptionHandler.java`
5. Добавлен интеграционный тест timeout-кейса:
   - `shouldReturnGatewayTimeoutWhenUpstreamIsSlow`
   - `src/test/java/ru/school21/reliability/web/GamesControllerIntegrationTest.java`
6. Дополнительно покрыт connection-timeout сценарий:
   - `shouldReturnGatewayTimeoutWhenUpstreamConnectionTimesOut`
   - `src/test/java/ru/school21/reliability/web/ConnectionTimeoutIntegrationTest.java`
