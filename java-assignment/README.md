# Java Code Assignment

A Quarkus application that manages warehouses, stores, products and which warehouse fulfils which product for which store. The tasks are described in [CODE_ASSIGNMENT.md](CODE_ASSIGNMENT.md).

## Requirements

- JDK 17 or later, with `JAVA_HOME` set
- Docker, or any PostgreSQL database

On Windows, use `mvnw.cmd` instead of `./mvnw`.

## Run it

### Development mode

With Docker running, Quarkus starts a PostgreSQL container by itself:

```sh
./mvnw quarkus:dev
```

### Packaged application

```sh
docker compose up -d
./mvnw package -DskipTests
java -jar target/quarkus-app/quarkus-run.jar
```

The application listens on <http://localhost:8080> and the supplied product page is at <http://localhost:8080/index.html>. Everything else is available through the API below. It recreates its tables and sample data at every start, as in the original code base.

## Test it

```sh
./mvnw verify
```

This runs the unit, API and packaged-application tests, and fails when line or branch coverage is below 80%. The report is written to `target/site/jacoco/index.html`.

### Using your own database

Set these variables to run the tests or development mode without the automatic container. This also helps if Quarkus can't talk to your Docker version. **The tables are dropped and recreated**, so use an empty database. These values match `docker-compose.yml`:

```sh
export QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:15432/quarkus_test
export QUARKUS_DATASOURCE_USERNAME=quarkus_test
export QUARKUS_DATASOURCE_PASSWORD=quarkus_test
```

In PowerShell, use `$env:QUARKUS_DATASOURCE_JDBC_URL = "..."`.

## API

| Method and path | Purpose |
|---|---|
| `GET /warehouse` | List active warehouses |
| `POST /warehouse` | Create a warehouse |
| `GET /warehouse/{id}` | Get an active warehouse |
| `DELETE /warehouse/{id}` | Archive a warehouse |
| `POST /warehouse/{businessUnitCode}/replacement` | Replace the active warehouse of a business unit |
| `GET`, `POST`, `PUT`, `PATCH`, `DELETE` on `/store` | Manage stores |
| `GET`, `POST`, `PUT`, `DELETE` on `/product` | Manage products |
| `GET /fulfilment?storeId={id}` | List fulfilment assignments, optionally of one store |
| `POST /fulfilment` | Let a warehouse fulfil a product for a store |
| `DELETE /fulfilment/{id}` | End an assignment |

```sh
curl -X POST localhost:8080/warehouse -H 'Content-Type: application/json' \
  -d '{"businessUnitCode":"MWH.100","location":"EINDHOVEN-001","capacity":50,"stock":10}'

curl -X POST localhost:8080/warehouse/MWH.100/replacement -H 'Content-Type: application/json' \
  -d '{"location":"EINDHOVEN-001","capacity":60,"stock":10}'

curl -X POST localhost:8080/fulfilment -H 'Content-Type: application/json' \
  -d '{"storeId":1,"productId":1,"warehouseBusinessUnitCode":"MWH.012"}'
```

Errors are JSON with a `code` and an `error` message: 400 for a broken business rule, 404 for something that doesn't exist, 409 for a conflict with existing data, and 422 for an invalid store or product request.

## Design decisions

### Stores and the legacy system

`StoreResource` fires a `StoreChanged` event, and `LegacyStoreSynchronizer` observes it with `TransactionPhase.AFTER_SUCCESS`. The legacy system is therefore only called after the commit, and never after a rollback.

If the application stops between the commit and the call, that call is lost. Guaranteed delivery would need a transactional outbox: save the event in the same transaction and have a separate job send it with retries. That goes beyond this task.

Two existing bugs were fixed along the way. `PATCH` could not change a stock of 0, and updates sent the request body to the legacy system instead of the stored store.

### Warehouses

- The use cases hold the rules and depend only on interfaces (ports), so they are tested without a database.
- Every warehouse change takes the same PostgreSQL advisory lock. Without it, two simultaneous requests could both pass a location limit. Warehouse changes are rare, so waiting briefly is acceptable. A unique index on active business unit codes is a second safeguard.
- Replacing a warehouse archives the old one and creates the new one in a single transaction.

### Fulfilment (bonus)

Assignments refer to a warehouse by business unit code, so they carry over when it is replaced. Archiving a warehouse without a replacement ends its assignments.

## Assumptions

- A location's maximum capacity applies to the sum of its active warehouses, as the comment in `Location` states.
- `{id}` in `/warehouse/{id}` is the database id, as in the supplied integration test.
- Archived warehouses stay in the database but are not returned by the API. Their business unit code can be used again.
- A replacement may be at another valid location. The replaced warehouse doesn't count towards the location's limits.
- The supplied warehouse `MWH.001` (capacity 100, location maximum 40) already breaks the rules. It is left as is, but its replacement has to comply.

## Troubleshooting

If IntelliJ doesn't recognise the generated code, add `target/generated-sources/jaxrs` as a generated sources folder.
