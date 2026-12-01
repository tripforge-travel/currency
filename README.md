# currency

Exchange rates for TripForge, and conversion of amounts into the customer's currency. Called by `search`
(to show every price in the customer's currency) and `pricing` (for fares set in another currency).
Owned by the Shopping team. Java 21, Spring Boot 3.3.

## How it works

- The rate table lives in Redis (key `currency:rates`, one JSON value: base, rates, `updatedAt`).
- In test environments the source is a **fixed table** in configuration (`currency.rates`, units per 1 USD).
  It is written to Redis on start and then every `currency.refresh-interval` (10 minutes). If Redis has no
  table when a request arrives, the table is written first.
- Cross rates are computed from the USD table (6 decimal places). Converted amounts are rounded half-up to the
  target currency's minor unit (2 decimals for EUR, 0 for JPY/KRW, …).
- Each conversion is worked out once per rate table (keyed by the table's `updatedAt`, currency pair and
  amount) and then answered from memory.

## API

| Method | Path | Description |
|---|---|---|
| `GET` | `/rates?base=EUR` | Units of every supported currency per 1 `base` (default `USD`); `400` for an unknown currency |
| `POST` | `/convert` | Converts one or many amounts, each in its own currency, into `to` |

```
POST /convert
{"to":"EUR","amounts":[{"currency":"USD","amount":100.00},{"currency":"GBP","amount":79.00}]}

200
{"to":"EUR","ratesUpdatedAt":"2027-03-01T10:00:00Z",
 "results":[{"currency":"USD","amount":100.00,"rate":0.92,"converted":92.00},
            {"currency":"GBP","amount":79.00,"rate":1.164557,"converted":92.00}]}
```
Up to 1,000 amounts per call. Errors are RFC 7807 problem details.

## Configuration

| Env / property | Meaning |
|---|---|
| `REDIS_HOST`, `REDIS_PORT` | ElastiCache (TLS on via `spring.data.redis.ssl.enabled` in `deploy/values.yaml`) |
| `REDIS_PASSWORD` | secret `tripforge/perf/currency/redis` |
| `currency.base` | `USD` |
| `currency.rates.<CODE>` | the fixed table: units per 1 USD (28 currencies) |
| `currency.refresh-interval` | `PT10M` |

Actuator (port 8080): `health` (liveness/readiness), `info` (git commit), `env`, `prometheus`.
Logs are JSON on stdout with the trace ID from the OpenTelemetry agent.

## Build

```
mvn -B -ntp verify     # target/app.jar
```
Deployed with the platform's `tripforge-service` chart and `deploy/values.yaml` + `deploy/values-perf.yaml`.
