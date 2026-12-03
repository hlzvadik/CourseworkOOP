# Многопоточный агрегатор данных из REST API

Java-приложение на Spring Boot, которое периодически опрашивает три открытых REST API, преобразует ответы к общей модели `AggregatedRecord` и сохраняет результаты в JSON или CSV.

## Используемые API

| Источник в приложении | API | Назначение | Параметры запроса из конфигурации |
|---|---|---|---|
| `weather` | [Open-Meteo](https://open-meteo.com/en/docs) | Текущая погода: температура, скорость ветра, влажность | `latitude`, `longitude`, `current` |
| `crypto` | [CoinGecko](https://docs.coingecko.com/reference/coins-markets) | Рыночные данные криптовалют: цена, капитализация, изменение цены | `vs_currency`, `ids` |
| `hackernews` | [Hacker News Algolia Search](https://hn.algolia.com/api) | Поиск публикаций: заголовок, автор, баллы, комментарии | `query`, `tags`, `hitsPerPage` |

Все три API возвращают JSON и принимают query-параметры. В `application.yml` для каждого источника заданы несколько различных наборов параметров, поэтому выполняются отдельные задачи опроса для каждой комбинации источника и параметров.

## Требования

- JDK 21 или новее;
- Maven 3.9+;
- доступ к интернету для обращения к внешним API.

## Сборка и запуск

Из корневого каталога проекта:

```bash
mvn clean package
java -jar target/CourseworkOOP-1.0-SNAPSHOT.jar
```

Для запуска из Maven:

```bash
mvn spring-boot:run
```

Приложение читает настройки из `src/main/resources/application.yml`. Параметры по умолчанию:

```yaml
poll:
  n: 8                 # максимальное число одновременно выполняемых задач
  t: 100               # задержка в секундах после завершения задачи до её повтора
  file_type: json      # json или csv
  output_file_name: data
  write_type: new      # new или append
```

Путь к файлу строится из `output_file_name` и расширения, соответствующего `file_type` (например, `data.json`). `write_type: new` начинает с нового файла, `append` добавляет результаты к уже сохранённым.

## REST API управления

Базовый адрес при локальном запуске: `http://localhost:8080`.

### Запустить опрос

`POST /polling/start`

Все поля тела необязательны. Неуказанные поля берутся из `application.yml`. Если `apiVariables` передан для источника, он заменяет конфигурационный список наборов параметров этого источника.

```bash
curl -X POST http://localhost:8080/polling/start \
  -H 'Content-Type: application/json' \
  -d '{
    "n": 4,
    "t": 30,
    "fileType": "JSON",
    "outputFileName": "result",
    "writeType": "NEW",
    "apiVariables": {
      "weather": [
        {"latitude": "52.52", "longitude": "13.41", "current": "temperature_2m,wind_speed_10m,relative_humidity_2m"},
        {"latitude": "60.00", "longitude": "30.38", "current": "temperature_2m,wind_speed_10m,relative_humidity_2m"}
      ],
      "crypto": [
        {"vs_currency": "usd", "ids": "bitcoin,ethereum"},
        {"vs_currency": "eur", "ids": "bitcoin,ethereum"}
      ],
      "hackernews": [
        {"query": "java", "tags": "story", "hitsPerPage": "5"},
        {"query": "python", "tags": "story", "hitsPerPage": "5"}
      ]
    }
  }'
```

Успешный запуск возвращает HTTP 200 и перечень активированных источников. Повторный запуск уже работающего опроса возвращает HTTP 409.

### Остановить опрос

`POST /polling/stop`

```bash
curl -X POST http://localhost:8080/polling/stop
```

### Получить состояние

`GET /polling/status`

```bash
curl http://localhost:8080/polling/status
```

Возвращает `running`, `activeSources`, `n` и `t`.

### Прочитать сохранённые данные

`GET /data` — все записи.

`GET /data?source=weather` — записи одного источника. Допустимые значения `source`: `weather`, `crypto`, `hackernews`.

```bash
curl http://localhost:8080/data
curl 'http://localhost:8080/data?source=crypto'
```

Неизвестный источник возвращает HTTP 400.

## Архитектура

- `entities/request` — описание адресов API, параметров по умолчанию и построение URL.
- `http/HttpApiClient` и `http/HttpFetcher` — HTTP-вызовы и обработка сетевых ошибок.
- `entities/response` — DTO ответов конкретных API.
- `entities/agregate` — интерфейс `DataSource`, парсинг и преобразование ответов в общую модель `AggregatedRecord`.
- `storage` — интерфейс `Storage`, реализации `JsonStorage` и `CsvStorage`, фабрика `StorgeFactory`. Методы чтения и записи синхронизированы.
- `http/PollTask` — одна задача опроса одного источника с одним набором параметров; пишет события начала и окончания в лог.
- `http/PollingScheduler` — управление периодическими задачами и пулом потоков; при завершении контекста выполняет остановку пула.
- `service` — бизнес-логика запуска/остановки опроса и чтения данных.
- `controller` — REST-контроллеры; бизнес-логика находится в сервисах.
- `AppContext` — конфигурация и сборка компонентов приложения.

## Тестирование и покрытие

Запустить тесты:

```bash
mvn test
```

Проверить сборку и порог покрытия JaCoCo:

```bash
mvn clean verify
```

Отчёт JaCoCo создаётся в `target/site/jacoco/index.html`. Проверка `verify` настроена на минимальное покрытие строк 70% для включённых в правило классов.

Тесты используют JUnit 5 и Mockito. Внешние REST API не вызываются: `HttpFetcher` подменяется моками. Проверяются парсинг и маппинг всех трёх источников, JSON/CSV-хранилища, фабрика хранилищ, сервисы, планировщик, обработка ошибок HTTP и REST-эндпоинты через MockMvc. Для многопоточного сценария применяется `CountDownLatch`, а не одиночный `Thread.sleep()`.
