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

# Задание 5. Rate Limiter

## Вопросы тимлида и ответы

1. **Для чего нужен Rate Limiter?**
   - Ограничивает частоту запросов, чтобы сервис не перегружался.
   - Дает предсказуемое поведение при всплесках нагрузки.

2. **Почему лучше "отбить" часть запросов, чем пытаться обработать все?**
   - Без ограничений сервис может деградировать полностью и начать ошибаться для всех.
   - Частичный отказ (для части запросов) сохраняет доступность для остальных клиентов.

3. **Кейс: период 1s, rate=10, в конце первой секунды 10 запросов и в начале второй еще 10. Что произойдет?**
   - Для fixed-window можно получить всплеск 20 запросов на границе окон.
   - Для скользящего окна/алгоритмов token bucket часть всплеска будет отбита.
   - Поэтому важно понимать алгоритм конкретной библиотеки и подбирать параметры под SLA.

4. **Как настроить лимит 0.2 запроса в секунду?**
   - Эквивалентно 1 запросу в 5 секунд:
     - `limit-for-period=1`
     - `limit-refresh-period=5s`

5. **Какой HTTP код вернуть при срабатывании Rate Limiter?**
   - `429 Too Many Requests`.

6. **Где лучше ставить Rate Limiter: на API-шлюзе или в приложении?**
   - На шлюзе (Gateway):
     - Плюсы: раньше отсекаем лишние запросы, разгружаем сервисы, централизованное управление лимитами.
     - Минусы: сложнее учитывать бизнес-контекст конкретного метода (например, разные лимиты для разных операций внутри одного сервиса).
   - В приложении (Service):
     - Плюсы: лимиты можно ставить точечно на конкретный use-case/метод/пользователя/операцию.
     - Минусы: запрос уже дошел до сервиса, значит часть ресурсов уже потрачена.
   - Практический подход: двухуровневая защита.
     - Грубый лимит на gateway (периметр).
     - Точный бизнес-лимит в сервисе (внутри доменной логики).
   - Почему это важно:
     - только gateway без service не защищает отдельные дорогие методы;
     - только service без gateway хуже защищает от массовых всплесков и DDoS на периметре.

7. **Где еще полезен Rate Limiter, кроме защиты от перегрузки?**
   - Ограничение стоимости дорогих операций.
   - Защита внешних интеграций с лимитами провайдера.
   - Анти-абьюз/анти-брутфорс для чувствительных endpoint-ов.

## Параметры Rate Limiter (что мы задали и зачем)

1. `resilience4j.ratelimiter.instances.games-recommendations.limit-for-period`
   - Сколько запросов можно пропустить за один период обновления.
   - У нас:
     - в `application.yml`: `1000` (мягкий рабочий лимит, чтобы не мешать обычной разработке);
     - в `application-rate-limit-test.yml`: `2` (жесткий лимит для воспроизводимого теста).

2. `resilience4j.ratelimiter.instances.games-recommendations.limit-refresh-period`
   - Длина окна/периода, после которого лимит пополняется.
   - У нас:
     - в `application.yml`: `1s`;
     - в `application-rate-limit-test.yml`: `10s` (чтобы в коротком тесте гарантированно получить отклоненные запросы).

3. `resilience4j.ratelimiter.instances.games-recommendations.timeout-duration`
   - Сколько ждать свободного разрешения (permit), если лимит уже исчерпан.
   - У нас: `0` (не ждем, сразу отклоняем запрос и возвращаем `429`).
   - Зачем: API отвечает быстро и предсказуемо, не держит потоки в ожидании.

4. Связанный параметр ответа клиенту:
   - `RequestNotPermitted -> 429 Too Many Requests` в `GlobalExceptionHandler`.
   - Это делает поведение API единообразным при срабатывании limiter.

## RPS/RTS: что это и как считать

1. Обычно используют термин **RPS** (`Requests Per Second`) 
   - сколько запросов приходит/обрабатывается в секунду.

2. Базовый расчет:
   - `RPS = количество запросов / длительность интервала в секундах`.
   - Пример: 6000 запросов за 120 секунд => `RPS = 6000 / 120 = 50`.

3. Как связать RPS и лимит Rate Limiter:
   - Если `limit-for-period = 10`, `limit-refresh-period = 1s`, то целевой лимит примерно `10 RPS`.
   - Если `limit-for-period = 1`, `limit-refresh-period = 5s`, то это `0.2 RPS`.

4. Практика подбора лимита:
   - взять целевой SLA и емкость сервиса (по нагрузочным тестам);
   - выбрать безопасный рабочий RPS ниже точки деградации;
   - зафиксировать лимит на gateway и уточнить критичные лимиты в сервисе.

## Какие лимиты у нас сейчас и какие могут быть еще

1. Что реализовано сейчас:
   - В проекте сделан **входящий limiter** на наш endpoint `GET /api/v1/games/recommendations`.
   - Это защита нашего сервиса от перегрузки со стороны клиентов.

2. Что можно добавить следующим шагом:
   - **Исходящий limiter** на методы gateway (например, вызов recommendation-service).
   - Это защита внешнего поставщика от избыточных вызовов с нашей стороны и соблюдение его квот.

3. Зачем нужны оба:
   - Входящий limiter защищает нашу инфраструктуру и стабильность API.
   - Исходящий limiter защищает интеграции и снижает риск `429`/блокировок от внешних сервисов.
   - Вместе они дают более устойчивую систему под всплесками и сбоями.

## Сделано

1. Добавлена библиотека для Rate Limiter:
   - `io.github.resilience4j:resilience4j-spring-boot3`
   - `org.springframework.boot:spring-boot-starter-aop`
   - файл: `build.gradle.kts`
2. Установлено ограничение на метод контроллера:
   - `@RateLimiter(name = "games-recommendations")` на endpoint рекомендаций
   - файл: `src/main/java/ru/school21/reliability/web/controller/GamesController.java`
3. Реализована обработка срабатывания лимитера:
   - `RequestNotPermitted -> 429 Too Many Requests`
   - единый формат error-response
   - файл: `src/main/java/ru/school21/reliability/web/error/GlobalExceptionHandler.java`
4. Настройки limiter вынесены в Spring Boot конфиги:
   - базовый профиль: `src/main/resources/application.yml`
   - runtime-профиль для ручной проверки через REST Client: `src/main/resources/application-rate-limit-test.yml`
   - тестовый профиль для явного срабатывания: `src/test/resources/application-rate-limit-test.yml`
5. Добавлен интеграционный тест, который провоцирует срабатывание limiter:
   - `shouldProcessPartOfRequestsAndRejectTheRestWithTooManyRequests`
   - проверка: часть запросов `200`, часть `429`, плюс проверка тела ошибки
   - файл: `src/test/java/ru/school21/reliability/web/RateLimiterIntegrationTest.java`
6. Для ручной проверки в `rest/rate-limiter.http` приложение нужно запускать с профилями:
   - `dev-mode,rate-limit-test`
7. Удобный способ ручной проверки через IntelliJ IDEA:
   - запустить Run Configuration: `Game Recommendation (rate-limit-test)`
   - открыть и выполнить запросы из файла: `rest/rate-limiter.http`
   - ожидаемо: первые 2 запроса `200`, последующие в окне лимита `429`

# Задание 6. Circuit Breaker

## Вопросы тимлида и ответы

1. **Для чего нужен Circuit Breaker? Почему так называется?**
   - Circuit Breaker защищает систему от каскадных сбоев при проблемах внешнего сервиса.
   - Когда ошибок слишком много, он «размыкает цепь» и перестает отправлять новые запросы во внешний сервис.
   - Аналогия с электрическим автоматом: при аварии цепь разрывается, чтобы не сгорело всё остальное.

2. **Как работает Circuit Breaker?**
   - `CLOSED`: запросы проходят, собирается статистика ошибок.
   - `OPEN`: новые запросы не отправляются наружу, сразу получают локальный отказ.
   - `HALF_OPEN`: после паузы пускается ограниченное число пробных запросов; если успешно — обратно в `CLOSED`, иначе снова `OPEN`.

3. **Как обработать ситуацию, когда запрос не отправлен из-за Circuit Breaker?**
   - Обрабатывать `CallNotPermittedException` и возвращать клиенту предсказуемый код/тело ошибки.
   - В проекте это `503 Service Unavailable` с единым форматом error-response.

4. **Как подобрать параметры Circuit Breaker?**
   - По прод-метрикам ошибок/латентности и по нагрузочным тестам.
   - Важно подобрать размер окна, минимальное число вызовов, порог ошибки и время в `OPEN`.
   - Цель: не срабатывать слишком рано, но и не продолжать «добивать» упавший upstream.

5. **Что будет при слишком маленьком пороге или слишком коротком ожидании?**
   - Слишком маленький порог: частые ложные срабатывания, деградация доступности.
   - Слишком короткий `waitDurationInOpenState`: частые бесполезные «пробы», лишняя нагрузка на нестабильный сервис.

6. **Порог лучше абсолютный или относительный?**
   - Обычно удобнее относительный (процент ошибок), но только при достаточном `minimum-number-of-calls`.
   - На очень малом числе вызовов процент может быть шумным, поэтому важна минимальная выборка.

## Сделано

1. Добавлен Circuit Breaker на вызов recommendation-сервиса:
   - `@CircuitBreaker(name = "recommendation-service-cb")`
   - файл: `src/main/java/ru/school21/reliability/adapter/recommendation/RecommendationGateway.java`
2. Настроена заглушка recommendation-сервиса на ошибку:
   - для `userId=u-cb-fail` WireMock возвращает `500`
   - файл: `src/main/java/ru/school21/reliability/adapter/config/DevModeStubConfiguration.java`
3. Добавлена обработка открытого breaker:
   - `CallNotPermittedException -> 503 Service Unavailable`
   - единый формат ошибки
   - файл: `src/main/java/ru/school21/reliability/web/error/GlobalExceptionHandler.java`
4. Настройки Circuit Breaker вынесены в конфиг:
   - рабочие параметры: `src/main/resources/application.yml`
   - тестовый профиль для быстрого открытия breaker: `src/test/resources/application-circuit-breaker-test.yml`
5. Добавлен интеграционный тест, который открывает breaker и проверяет, что вызовы во внешний сервис прекращаются:
   - `shouldOpenCircuitBreakerAndStopSendingRequestsToRecommendationService`
   - файл: `src/test/java/ru/school21/reliability/web/CircuitBreakerIntegrationTest.java`
   - проверка: после открытия breaker часть ответов `503`, а количество реальных запросов к recommendation-stub не растет.
6. Добавлен runtime-профиль для ручной демонстрации Circuit Breaker:
   - `src/main/resources/application-circuit-breaker-test.yml`
   - запуск с профилями: `dev-mode,circuit-breaker-test`
7. Добавлен bash-скрипт для ручной проверки с замером времени ответов:
   - `scripts/check-circuit-breaker.sh`
   - скрипт отправляет серию запросов, печатает `status` и `time_total_sec` для каждого запроса, а в конце выводит `total_requests` и количество ответов по каждому HTTP-коду.
8. Добавлен Run Configuration для IDEA:
   - `Game Recommendation (circuit-breaker-test)`
   - файл: `.idea/runConfigurations/Game_Recommendation_circuit_breaker_test.xml`

## Параметры Circuit Breaker

1. `resilience4j.circuitbreaker.instances.recommendation-service-cb.sliding-window-type=COUNT_BASED`
   - Окно статистики считается по числу вызовов, а не по времени.
   - Это удобно, когда хотим открывать breaker после фиксированного количества неудачных запросов.

2. `sliding-window-size`
   - Размер окна статистики (сколько последних вызовов учитывать).
   - В `application.yml`: `100` (более стабильная оценка в рабочем режиме).
   - В `application-circuit-breaker-test.yml`: `4` (быстрое воспроизводимое открытие в тесте).

3. `minimum-number-of-calls`
   - Минимум вызовов до начала расчета failure rate.
   - В `application.yml`: `20` (чтобы не реагировать на случайный шум из 1-2 ошибок).
   - В тестовом профиле: `4` (чтобы не делать длинные прогоны).

4. `failure-rate-threshold=50`
   - Порог процента ошибок, при котором breaker открывается.
   - Значение `50` означает: если половина и более вызовов в окне ошибочные, переходим в `OPEN`.

5. `wait-duration-in-open-state`
   - Сколько держать breaker в состоянии `OPEN` до перехода в `HALF_OPEN`.
   - В `application.yml`: `30s` (разумная пауза на восстановление upstream).
   - В тестовом профиле: `60s` (чтобы в тесте breaker гарантированно оставался `OPEN`, без флапов).

6. `permitted-number-of-calls-in-half-open-state`
   - Сколько пробных вызовов разрешено в `HALF_OPEN`.
   - В `application.yml`: `5`.
   - В тестовом профиле: `2`.
   - Если пробные вызовы успешны — breaker закрывается; если нет — снова открывается.

# Задание 7. Retry

## Вопросы тимлида и ответы

1. **Для чего нужен Retry?**
   - Retry нужен для автоматического повтора временно неуспешного вызова (сеть, кратковременный сбой upstream, перегрузка).
   - Цель: повысить вероятность успешного ответа без ручного повтора со стороны клиента.

2. **Какие параметры можно настраивать?**
   - `maxAttempts` — максимум попыток (включая первую).
   - `delay` между попытками.
   - `multiplier` (для роста задержки).
   - список исключений/статусов, для которых retry разрешен.

3. **Что такое exponential backoff и чем отличается от обычного повтора?**
   - Обычный повтор: фиксированная задержка между попытками.
   - Exponential backoff: задержка растет (например, 100ms -> 200ms -> 400ms), уменьшая давление на проблемный сервис.

4. **Как выбрать минимальный интервал до повтора?**
   - По latency и SLA: повтор не должен выходить за общий budget запроса.
   - Интервал должен быть достаточным, чтобы кратковременная проблема успела уйти.

5. **Почему важно ограничивать число попыток?**
   - Бесконечные/длинные повторы увеличивают задержки, перегружают зависимые сервисы и усиливают каскадные сбои.

6. **При всех ли ошибках нужно делать Retry (403/429)?**
   - Нет, не при всех.
   - `403 Forbidden` обычно не временная ошибка доступа — повторять бессмысленно.
   - `429 Too Many Requests` может быть временной, повтор допустим с паузой (желательно с учетом `Retry-After`).

## Сделано

1. Добавлена библиотека Spring Retry:
   - `org.springframework.retry:spring-retry`
   - файл: `build.gradle.kts`
2. Включен механизм retry в приложении:
   - `@EnableRetry`
   - файл: `src/main/java/ru/school21/reliability/GameRecommendationServiceApplication.java`
3. Настроены повторы на вызове recommendation-сервиса:
   - `@Retryable` на `RecommendationGateway.findRecommendedGameIds(...)`
   - retry включается для:
     - `ResourceAccessException`
     - `HttpServerErrorException`
     - `HttpClientErrorException.TooManyRequests`
   - файл: `src/main/java/ru/school21/reliability/adapter/recommendation/RecommendationGateway.java`
4. Настройки retry вынесены в Spring Boot конфиг:
   - `retry.recommendation.max-attempts`
   - `retry.recommendation.delay-ms`
   - `retry.recommendation.multiplier`
   - файл: `src/main/resources/application.yml`
5. Для теста настроена заглушка recommendation-сервиса со сценарием:
   - для `userId=u-retry` сначала `500`, потом `500`, затем `200`
   - файл: `src/main/java/ru/school21/reliability/adapter/config/DevModeStubConfiguration.java`
6. Добавлен интеграционный тест retry-кейса:
   - `shouldReturnSuccessfulResponseOnThirdAttempt`
   - проверка, что итоговый ответ успешен и в recommendation-stub ушло ровно 3 запроса
   - файл: `src/test/java/ru/school21/reliability/web/RetryIntegrationTest.java`
7. Добавлен тестовый профиль retry:
   - `src/test/resources/application-retry-test.yml`
8. Добавлен runtime-профиль и Run Configuration для ручной проверки:
   - профиль: `src/main/resources/application-retry-test.yml`
   - IDEA: `.idea/runConfigurations/Game_Recommendation_retry_test.xml`
   - запуск с профилями: `dev-mode,retry-test`
9. Добавлен bash-скрипт для ручного прогона retry-сценария:
   - `scripts/check-retry.sh`
   - скрипт отправляет запрос `userId=u-retry` и выводит HTTP-код, `time_total_sec` и тело ответа.
10. Добавлен REST-файл для ручной проверки retry:
   - `rest/retry.http`
   - запуск приложения: `dev-mode,retry-test`

## Практические уточнения по Retry

1. Порядок паттернов в нашем потоке:
   - `RateLimiter` ограничивает входящий трафик;
   - `Retry` повторяет временно неуспешный outbound-вызов;
   - `CircuitBreaker` при накоплении ошибок размыкает цепь и перестает отправлять новые вызовы в upstream.

2. Как читать `time_total_sec` в `scripts/check-retry.sh`:
   - это суммарное время одного клиентского запроса до нашего API;
   - отдельные времена 1-й/2-й/3-й попытки retry внутри бэкенда в этом скрипте не видны.

3. Какие ошибки ретраим на практике:
   - обычно не ретраим `403 Forbidden` (как правило, не временная проблема);
   - ограниченно ретраим `429`, `5xx` и timeout-ошибки;
   - всегда ограничиваем число попыток и задержку, чтобы не создать retry storm.

# Задание 8. Fallback

## Вопросы тимлида и ответы

1. **Для чего нужен Fallback?**
   - Fallback дает клиенту альтернативный ответ, когда основной источник данных недоступен.
   - Это снижает число жестких ошибок и улучшает пользовательский опыт.

2. **Что можно вернуть клиенту при отсутствии актуальных данных?**
   - Рекомендацию по умолчанию, частичный результат, кэшированный ответ или понятное сервисное сообщение.
   - Важно явно обозначать, что это деградированный/резервный ответ.

3. **Когда нельзя возвращать альтернативный содержательный ответ вместо ошибки?**
   - Когда есть требования строгой точности/актуальности (финансы, юридически значимые операции, критичные бизнес-решения).
   - Когда fallback может ввести пользователя в заблуждение и причинить ущерб.

## Сделано

1. Реализован fallback на вызове recommendation-сервиса через resilience4j Circuit Breaker:
   - `@CircuitBreaker(..., fallbackMethod = "fallbackRecommendations")`
   - файл: `src/main/java/ru/school21/reliability/adapter/recommendation/RecommendationGateway.java`
2. Добавлена настройка рекомендации по умолчанию в Spring Boot конфиг:
   - `fallback.recommendation.default-game-ids`
   - файл: `src/main/resources/application.yml`
3. Добавлен рубильник включения fallback:
   - `fallback.recommendation.enabled`
   - по умолчанию `false`, чтобы поведение без fallback было явным
   - файл: `src/main/resources/application.yml`
4. Добавлены профильные настройки для ручной и тестовой проверки:
   - runtime: `src/main/resources/application-fallback-test.yml`
   - test: `src/test/resources/application-fallback-test.yml`
5. Добавлен интеграционный тест fallback-сценария:
   - `shouldReturnFallbackRecommendationWhenRecommendationServiceIsDown`
   - файл: `src/test/java/ru/school21/reliability/web/FallbackIntegrationTest.java`
   - проверка: при падении recommendation-сервиса возвращается `200` и рекомендация по умолчанию.
6. Добавлен интеграционный тест с выключенным fallback:
   - `shouldReturnServerErrorWhenFallbackIsDisabled`
   - файл: `src/test/java/ru/school21/reliability/web/FallbackDisabledIntegrationTest.java`
   - проверка: при `fallback.enabled=false` возвращается `500`, а не fallback-ответ.
7. Добавлен REST-файл для ручной проверки fallback:
   - `rest/fallback.http`
   - запуск приложения: `dev-mode,fallback-test`

## Как вместе работают Retry, Circuit Breaker и Fallback

1. Цепочка на методе `RecommendationGateway.findRecommendedGameIds(...)`:
   - сначала отрабатывают попытки `Retry` (если ошибка входит в retry-список);
   - ошибки попыток учитываются в статистике `Circuit Breaker`;
   - если после retry ошибка сохраняется (или breaker уже `OPEN`), `Circuit Breaker` вызывает `fallbackMethod`.

2. Почему при падении upstream мы получаем `200`, а не `500`:
   - у `@CircuitBreaker` задан `fallbackMethod = "fallbackRecommendations"`;
   - fallback-метод возвращает список `defaultGameIds`, поэтому контроллер получает валидный результат и отвечает `200`.

3. Когда вернется ошибка вместо fallback:
   - если `fallback.recommendation.enabled=false`, fallback-метод пробрасывает исходное исключение;
   - тогда ответ формируется общим обработчиком ошибок (`5xx`/`503` в зависимости от причины).

# Задание 9. Cache

## Вопросы тимлида и ответы

1. **Для чего нужно кэширование?**
   - Чтобы не делать лишние сетевые/базовые запросы к одним и тем же данным.
   - Это снижает latency и нагрузку на внешние сервисы.

2. **Какие риски несет кэш и как с ними бороться?**
   - Главный риск: устаревшие данные (stale data).
   - Снижаем риск через TTL, ограничение размера, стратегию инвалидации и выборочноe кэширование только подходящих данных.

3. **Какие данные стоит кэшировать?**
   - Чаще кэшируют данные, которые часто читаются и относительно редко меняются.
   - В нашем кейсе кэшируем детали игр (`game details`) — они подходят лучше, чем быстро меняющиеся данные вроде текущих цен/курсов.

4. **Как связано кэширование с Fallback?**
   - Кэш может выступать источником fallback-ответа при сбое upstream.
   - Даже если внешний сервис начал ошибаться, можно вернуть ранее успешно полученные данные.

5. **Локальный vs распределенный кэш?**
   - Локальный: простой и быстрый, но данные живут только в одном экземпляре приложения.
   - Распределенный: общий для всех инстансов, но сложнее в эксплуатации и обычно медленнее локального.

6. **От чего зависит TTL?**
   - От скорости изменения данных, требований к актуальности и допустимой доли устаревших ответов.
   - TTL — это компромисс между свежестью данных и производительностью.

## Как устроен наш кэш (Caffeine)

1. Где именно кэшируем:
   - На методе `GameGateway.findGameById(...)` стоит `@Cacheable(cacheNames = "gameDetails", key = "#gameId")`.
   - Ключ кэша — `gameId`, значение — `GameDetailsResponse`.

2. Что происходит при вызове:
   - Если `gameId` нет в кэше, идем во внешний game-service и кладем успешный ответ в кэш.
   - Если `gameId` уже есть в кэше, возвращаем значение локально, без сетевого вызова.

3. Какой CacheManager используем:
   - `CaffeineCacheManager` в `CacheConfiguration`.
   - Для кэша `gameDetails` задаем политику:
     - `expireAfterWrite(ttl)` — запись живет ограниченное время после создания.
     - `maximumSize(maximum-size)` — верхний предел количества записей в памяти.

4. Что означают параметры:
   - `cache.game-details.ttl`: время жизни записи (например, `5m`, `30s`).
   - `cache.game-details.maximum-size`: максимальный размер локального кэша (количество ключей).
   - Эти параметры позволяют балансировать свежесть данных, скорость ответов и расход памяти.

## Почему в cache-сценарии не срабатывают Retry/Circuit Breaker/Fallback

1. В нашем сценарии `u-cache` recommendation-service стабильно возвращает `gameId=303`.
2. Критичный участок — вызов `GameGateway.findGameById(303)`, где стоит `@Cacheable`.
3. Первый запрос:
   - кэша нет -> идем во внешний game-service -> получаем `200` -> сохраняем значение в кэш.
4. Второй запрос:
   - запись по `gameId=303` уже есть -> ответ возвращается из кэша без внешнего вызова.
5. Поэтому на втором запросе:
   - не возникает исключения внешнего вызова;
   - `Retry/Circuit Breaker/Fallback` не вступают в работу;
   - клиент сразу получает данные из локального кэша.

## Сделано

1. Подключено локальное кэширование через Caffeine:
   - `org.springframework.boot:spring-boot-starter-cache`
   - `com.github.ben-manes.caffeine:caffeine:3.1.8`
   - файл: `build.gradle.kts`
2. Включен Spring Cache:
   - `@EnableCaching`
   - файл: `src/main/java/ru/school21/reliability/GameRecommendationServiceApplication.java`
3. Реализовано кэширование ответов сервиса с информацией об играх:
   - `@Cacheable(cacheNames = "gameDetails", key = "#gameId")` на `GameGateway.findGameById(...)`
   - файл: `src/main/java/ru/school21/reliability/adapter/game/GameGateway.java`
4. Настроен локальный Caffeine CacheManager:
   - TTL + ограничение размера кэша
   - файлы:
     - `src/main/java/ru/school21/reliability/adapter/config/CacheConfiguration.java`
     - `src/main/java/ru/school21/reliability/adapter/config/GameDetailsCacheProperties.java`
5. Вынесены параметры кэширования в Spring Boot конфиг:
   - `cache.game-details.ttl`
   - `cache.game-details.maximum-size`
   - файл: `src/main/resources/application.yml`
6. Настроены stubs для cache-сценария:
   - recommendation для `userId=u-cache` возвращает `gameIds=[303]`
   - game-service для `id=303`: сначала `200`, затем ошибки `500`
   - файл: `src/main/java/ru/school21/reliability/adapter/config/DevModeStubConfiguration.java`
7. Добавлен интеграционный тест:
   - `shouldReturnCachedGameDetailsEvenWhenGameServiceStartsFailing`
   - файл: `src/test/java/ru/school21/reliability/web/CacheIntegrationTest.java`
   - проверка: первый и второй вызов возвращают `200` и одинаковые данные игры, даже после перехода game-stub в ошибки.
8. Добавлен тестовый профиль для cache-кейса:
   - `src/test/resources/application-cache-test.yml`
9. Добавлен runtime-профиль для ручной проверки cache-параметров:
   - `src/main/resources/application-cache-test.yml`
   - в нем установлены отличающиеся параметры:
     - `cache.game-details.ttl=30s`
     - `cache.game-details.maximum-size=50`
10. Добавлен REST-файл для ручной проверки кэша:
   - `rest/cache.http`
   - запуск приложения: `dev-mode,cache-test`
11. Добавлен Run Configuration для IDEA:
   - `Game Recommendation (cache-test)`
   - файл: `.idea/runConfigurations/Game_Recommendation_cache_test.xml`
