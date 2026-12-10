# rimfrost-service-informationsutbyte-bff

Backend-for-frontend for informationsutbyte. Coordinates individual lookup via `rimfrost-service-individ` and income data via `rimfrost-service-informationsutbyte`.

This project uses Quarkus, the Supersonic Subatomic Java Framework.

If you want to learn more about Quarkus, please visit its website: <https://quarkus.io/>.

## Running the application in dev mode

You can run your application in dev mode that enables live coding using:

```shell script
./mvnw compile quarkus:dev
```

> **_NOTE:_** Quarkus now ships with a Dev UI, which is available in dev mode only at <http://localhost:9008/q/dev/>.

The application runs on port **9008** by default.

To run the full build locally (mirrors CI, skips Docker):

```shell script
./mvnw verify -Dquarkus.container-image.build=false
```

## Environment variables

| Variable | Default | Description |
|---|---|---|
| `INDIVID_URL` | `http://localhost:8081` | Base URL for rimfrost-service-individ |
| `INFORMATIONSUTBYTE_URL` | `http://localhost:8082` | Base URL for rimfrost-service-informationsutbyte |
| `CORS_ORIGINS` | `http://localhost:3000,http://localhost:3030` | Allowed CORS origins |

## Packaging and running the application

The application can be packaged using:

```shell script
./mvnw package
```

It produces the `quarkus-run.jar` file in the `target/quarkus-app/` directory.

The application is now runnable using `java -jar target/quarkus-app/quarkus-run.jar`.

## Packaging and running as Docker

Build a Docker image (requires Docker to be running locally):

```shell script
./mvnw package -Dquarkus.container-image.build=true
```

Launch container:

```shell script
docker run -p 9008:9008 \
  -e INDIVID_URL=http://host.docker.internal:8081 \
  -e INFORMATIONSUTBYTE_URL=http://host.docker.internal:8082 \
  rimfrost/rimfrost-service-informationsutbyte-bff
```

## REST endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/individ/sok` | Hämta individ med inkomster |
| `POST` | `/individ/inkomster` | Skapa en ny inkomst |
| `PATCH` | `/individ/inkomster/{inkomstId}` | Uppdatera en inkomst |
| `POST` | `/individ/inkomster/{inkomstId}/periodiseringar` | Skapa en ny periodisering |
| `PATCH` | `/individ/inkomster/{inkomstId}/periodiseringar/{periodiseringId}` | Uppdatera en periodisering |

Health (readiness + backend connectivity check): <http://localhost:9008/q/health>

## Design decisions

### Cross-spec type conversion

The BFF spec (`rimfrost-service-informationsutbyte-bff-openapi`) and the backend spec
(`rimfrost-service-informationsutbyte-openapi`) generate model classes into separate packages.
Rather than writing manual field-by-field mappers, the controller uses
`ObjectMapper.convertValue()` at each boundary crossing. This works because both specs define
the same field names and both use `JsonTypeInfo.As.EXISTING_PROPERTY` with the same discriminator
enum values for polymorphic types (`Inkomst`, `NyInkomst`).

The trade-off: schema drift between specs (renamed fields, changed discriminator values) will
fail at runtime rather than compile time. This is acceptable as long as both specs are
maintained by the same team and kept in sync. If the specs diverge independently, replacing
`convertValue` with MapStruct mappers would give compile-time safety.
