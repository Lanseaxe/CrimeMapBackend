# Crime Map Backend

Аналитический backend на Spring Boot для карты преступности Алматы поверх таблицы `crimes`.

## Краткий анализ задачи

Таблица хранит не только отдельные правонарушения, но и инциденты, где один `source_id` может иметь несколько строк. Поэтому backend должен уметь работать в двух режимах:

- `OFFENSES` - считать каждую строку таблицы как отдельное преступление;
- `INCIDENTS` - считать уникальные `source_id` как отдельные инциденты.

Это особенно важно для районных рейтингов, summary, top-crimes и heatmap, потому что иначе один инцидент с несколькими статьями будет искусственно завышать статистику.

## Архитектура

Структура проекта:

```text
src/main/java/kz/almaty/crimemap
├── config
├── controller
├── dto
├── entity
├── enums
├── repository
└── service
```

Используемый подход:

- `controller` - HTTP API для фронтенда;
- `service` - бизнес-логика и выбор сценариев агрегации;
- `repository` - аналитические SQL-запросы через `NamedParameterJdbcTemplate`;
- `entity` - описание таблицы `crimes` для понятной доменной модели;
- `dto` - ответы API;
- `enums` - режимы агрегации и параметры аналитики.

Для аналитических запросов выбран JDBC + native SQL, потому что такие выборки удобнее и прозрачнее реализовывать вручную, чем через обычный CRUD/JPA repository.

## Где считать по строкам, а где по инцидентам

По строкам (`OFFENSES`) логично считать:

- распределение всех правонарушений по `crime_name`;
- распределение по `severity`;
- карту в режиме "покажи все записи";
- summary по общему числу записей.

По инцидентам (`INCIDENTS`) логично считать:

- "самый преступный район", если нужно сравнивать именно инциденты;
- heatmap для оценки плотности инцидентов, а не числа строк;
- тренды по числу инцидентов;
- карту в режиме "один маркер = один incident".

Поэтому в API добавлен параметр `aggregationMode`.

## Endpoint'ы

### `GET /api/crimes/map`

Точки для карты с фильтрами, пагинацией и `aggregationMode`.

Поддерживает:

- `districtName`
- `year`
- `period`
- `quarterText`
- `severity`
- `organ`
- `statusText`
- `crimeName`
- `article`
- `cityName`
- `crimePlace`
- `occurredFrom`
- `occurredTo`
- `limit`
- `offset`
- `aggregationMode`

### `GET /api/crimes/filters`

Возвращает доступные значения фильтров:

- районы;
- типы преступлений;
- severity;
- годы;
- periods;
- quarter_text;
- organs;
- crime_place;
- statuses.

### `GET /api/crimes/summary`

Сводка по текущему фильтру:

- `totalOffenseRows`
- `totalIncidents`
- `primaryCount`
- `districtCount`
- `topCrime`
- `topDistrict`

### `GET /api/crimes/statistics/districts`

Рейтинг районов:

- `offenseCount`
- `incidentCount`
- `primaryCount`
- `sharePercent`

### `GET /api/crimes/statistics/top-crimes`

Топ преступлений:

- по текущему фильтру;
- по выбранному району;
- по самому преступному району через `target=MOST_DANGEROUS_DISTRICT`.

### `GET /api/crimes/statistics/crime-types`

Распределение по типам преступлений.

### `GET /api/crimes/statistics/severity`

Распределение по `severity`.

### `GET /api/crimes/statistics/heatmap`

Агрегированные точки для тепловой карты. Параметр `precision` управляет размером гео-сетки.

### `GET /api/crimes/statistics/trends`

Тренды с `groupBy=YEAR|QUARTER|PERIOD|MONTH`.

## Основные файлы

- `CrimeMapApplication` - запуск Spring Boot приложения.
- `entity/Crime.java` - сущность таблицы `crimes`.
- `enums/AggregationMode.java` - режим агрегации.
- `repository/CrimeAnalyticsRepository.java` - нативные SQL-запросы.
- `service/CrimeAnalyticsService.java` - orchestration бизнес-логики.
- `controller/CrimeAnalyticsController.java` - публичные endpoint'ы.
- `config/CorsConfig.java` - CORS для фронтенда.

## Примеры запросов

```http
GET /api/crimes/map?aggregationMode=INCIDENTS&districtName=Бостандыкский&year=2025&limit=200
```

```http
GET /api/crimes/summary?aggregationMode=OFFENSES&year=2025&severity=Тяжкое
```

```http
GET /api/crimes/statistics/districts?aggregationMode=INCIDENTS&year=2025
```

```http
GET /api/crimes/statistics/top-crimes?aggregationMode=OFFENSES&target=DISTRICT&districtName=Алмалинский&limit=10
```

```http
GET /api/crimes/statistics/top-crimes?aggregationMode=INCIDENTS&target=MOST_DANGEROUS_DISTRICT&year=2025
```

```http
GET /api/crimes/statistics/heatmap?aggregationMode=INCIDENTS&precision=3&year=2025
```

```http
GET /api/crimes/statistics/trends?aggregationMode=INCIDENTS&groupBy=MONTH&districtName=Медеуский
```

## Запуск

Требования:

- Java 17+
- Maven
- PostgreSQL с заполненной таблицей `crimes`

Пример запуска:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/crime_db"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="postgres"
$env:CORS_ALLOWED_ORIGINS="http://localhost:3000,http://localhost:5173"
mvn spring-boot:run
```

## application.yml

В проекте уже есть пример [src/main/resources/application.yml](src/main/resources/application.yml).

## Рекомендуемые индексы PostgreSQL

```sql
CREATE INDEX IF NOT EXISTS idx_crimes_source_id ON crimes(source_id);
CREATE INDEX IF NOT EXISTS idx_crimes_district_name ON crimes(district_name);
CREATE INDEX IF NOT EXISTS idx_crimes_occurred_at ON crimes(occurred_at);
CREATE INDEX IF NOT EXISTS idx_crimes_year_period ON crimes(year, period);
CREATE INDEX IF NOT EXISTS idx_crimes_quarter_text ON crimes(quarter_text);
CREATE INDEX IF NOT EXISTS idx_crimes_severity ON crimes(severity);
CREATE INDEX IF NOT EXISTS idx_crimes_status_text ON crimes(status_text);
CREATE INDEX IF NOT EXISTS idx_crimes_organ ON crimes(organ);
CREATE INDEX IF NOT EXISTS idx_crimes_city_name ON crimes(city_name);
CREATE INDEX IF NOT EXISTS idx_crimes_crime_place ON crimes(crime_place);
CREATE INDEX IF NOT EXISTS idx_crimes_crime_name ON crimes(crime_name);
CREATE INDEX IF NOT EXISTS idx_crimes_coordinates ON crimes(latitude, longitude);
```

Если будет большой объем данных и много `ILIKE` по `crime_name` и `article`, следующим шагом стоит добавить `pg_trgm` и GIN-индексы.
