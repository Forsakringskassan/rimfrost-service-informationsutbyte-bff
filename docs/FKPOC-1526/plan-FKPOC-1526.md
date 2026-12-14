# FKPOC-1526: Skapa rimfrost-service-informationsutbyte-bff

## Goal

Implement the BFF service that bridges `rimfrost-service-informationsutbyte-fe` and the two
backend services (`rimfrost-service-individ` and `rimfrost-service-informationsutbyte`).

The BFF exposes five endpoints defined in `rimfrost-service-informationsutbyte-bff-openapi`:

- `POST /individ/sok` — fetches individ data including inkomster (IUBFF-FR-01)
- `POST /individ/inkomster` — creates a new inkomst (IUBFF-FR-02)
- `PATCH /individ/inkomster/{inkomstId}` — updates a single inkomst (IUBFF-FR-03)
- `POST /individ/inkomster/{inkomstId}/periodiseringar` — creates a new periodisering (IUBFF-FR-04)
- `PATCH /individ/inkomster/{inkomstId}/periodiseringar/{periodiseringId}` — updates a periodisering (IUBFF-FR-05)

Requirements: `docs/krav.md` (prefix IUBFF).

`rimfrost-framework-bff` provides `GlobalExceptionMapper` (IUBFF-FR-06),
`OutgoingAuthorizationHeaderFilter` (IUBFF-FR-07.2), and `UpstreamHealthCheck`
(IUBFF-NFR-01.2). No manual wiring needed for these.

## Background

| Component | Source |
|-----------|--------|
| BFF server spec | `rimfrost-service-informationsutbyte-bff-openapi-jaxrs-spec:0.1.0` |
| Individ client spec | `rimfrost-service-individ-openapi-jaxrs-spec:1.0.4` |
| Informationsutbyte client spec | `rimfrost-service-informationsutbyte-openapi-jaxrs-spec:0.0.3` |
| Framework | `rimfrost-framework-bff:0.0.4` |

**Individ client** (`rimfrost-service-individ-openapi`): `IndividControllerApi` covers
`POST /individ/sok` via `searchIndivid(Idtyp)`.

**Informationsutbyte client** (`rimfrost-service-informationsutbyte-openapi`): two interfaces
used together:
- `IndividControllerApi` — `getIndivid(UUID id)` → `Individ`
- `InkomstControllerApi` — `postInkomst(UUID individId, PostInkomstRequest)` → `Inkomst`,
  `patchInkomst(UUID individId, UUID inkomstId, PatchInkomstRequest)` → `Inkomst`

`mottagare` and `handelsedatum` are not sent by the BFF — the backend derives them from the
Authorization header and sets the timestamp internally.

BFF `Idtyp` and individ-spec `Idtyp` share the same fields (`typId`/`varde`) but are different
generated Java types — a simple field-by-field conversion is needed.

BFF `@JsonTypeInfo(AS.PROPERTY)` writes the class name as discriminator; backend
`@JsonTypeInfo(EXISTING_PROPERTY)` expects the enum value. When converting BFF model objects
to backend types via `JsonNode`, patch the `typ` field to the enum string before deserializing.

Base package: `se.fk.github.informationsutbytebff`

## Steps

- [x] **1. Build spec JARs locally**

  Run `./gradlew publishToMavenLocal` in each spec repo:

  - `rimfrost-service-informationsutbyte-bff-openapi` → `0.0.3-SNAPSHOT`
  - `rimfrost-service-individ-openapi` → `1.0.3-SNAPSHOT`
  - `rimfrost-service-informationsutbyte-openapi` → `0.0.3-SNAPSHOT`

- [x] **2. Add spec JAR dependencies and configure pom.xml**

  Add to `pom.xml`:

  ```xml
  <dependency>
      <groupId>se.fk.rimfrost.service.informationsutbyte.bff</groupId>
      <artifactId>rimfrost-service-informationsutbyte-bff-openapi-jaxrs-spec</artifactId>
      <version>0.0.3-SNAPSHOT</version>
  </dependency>
  <dependency>
      <groupId>se.fk.rimfrost.api.individ</groupId>
      <artifactId>rimfrost-service-individ-openapi-jaxrs-spec</artifactId>
      <version>1.0.3-SNAPSHOT</version>
  </dependency>
  <dependency>
      <groupId>se.fk.rimfrost.informationsutbyte</groupId>
      <artifactId>rimfrost-service-informationsutbyte-openapi-jaxrs-spec</artifactId>
      <version>0.0.3-SNAPSHOT</version>
  </dependency>
  ```

  Add `quarkus.index-dependency` entries for all three spec JARs so Quarkus registers their
  generated types. Run `mvn test-compile -q`.

- [x] **3. Configure application.properties**

  ```properties
  quarkus.rest-client.individ.url=${INDIVID_URL:http://localhost:8081}
  quarkus.rest-client.informationsutbyte.url=${INFORMATIONSUTBYTE_URL:http://localhost:8082}
  ```

  Test URL overrides are injected dynamically via `QuarkusTestResourceLifecycleManager` —
  create `IndividWireMockTestResource` and `InformationsutbyteWireMockTestResource` with fixed
  ports (e.g. 9191, 9192) so stop/restart works reliably in unreachable-backend tests.

- [x] **4. Create REST clients**

  ## Design

  `integration/IndividClient.java`:
  ```java
  @RegisterRestClient(configKey = "individ")
  @Produces(MediaType.APPLICATION_JSON)
  @Consumes(MediaType.APPLICATION_JSON)
  public interface IndividClient extends
      se.fk.rimfrost.api.individ.jaxrsspec.controllers.generatedsource.IndividControllerApi { }
  ```

  `integration/InformationsutbyteClient.java`:
  ```java
  @RegisterRestClient(configKey = "informationsutbyte")
  @Produces(MediaType.APPLICATION_JSON)
  @Consumes(MediaType.APPLICATION_JSON)
  public interface InformationsutbyteClient extends
      se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.IndividControllerApi,
      se.fk.rimfrost.informationsutbyte.jaxrsspec.controllers.generatedsource.InkomstControllerApi { }
  ```

  Run `mvn test-compile -q`.

- [x] **5. Implement sokIndivid (IUBFF-FR-01)**

  ## Design

  `sokIndivid(SokIndividRequest request)`:

  1. Convert `request.getIndivid()` (BFF `Idtyp`) to individ-spec `Idtyp`.
  2. Call `individClient.searchIndivid(idtyp)` → individ UUID.
  3. Call `informationsutbyteClient.getIndivid(id)` → `Individ`.
  4. Map `fysiskPerson.inkomster` to BFF `List<Inkomst>` via `objectMapper.convertValue()`.
  5. Return `SokIndividResponse` wrapping `IndividData(inkomster)`.

  Run `mvn clean test`.

- [x] **6. Implement skapaInkomst (IUBFF-FR-02)**

  ## Design

  `skapaInkomst(SkapaInkomstRequest request)`:

  1. Look up individ UUID via `lookupIndividId(request.getIndivid())`.
  2. Convert BFF `NyInkomst` to backend `NyInkomst` via `JsonNode` — patch `typ` to enum value.
  3. Build `Informationsutbyteshandelse(uppgiftslamnandeTypId, kanaltypId, orsak)`.
  4. Call `informationsutbyteClient.postInkomst(individId, new PostInkomstRequest(nyInkomst, handelse))`.
  5. Convert returned backend `Inkomst` to BFF `Inkomst` via `objectMapper.convertValue()`.
  6. Return 201 with the created `Inkomst`.

  Run `mvn clean test`.

- [x] **7. Implement patchInkomst (IUBFF-FR-03)**

  ## Design

  `patchInkomst(UUID inkomstId, PatchInkomstRequest request)`:

  1. Look up individ UUID.
  2. Convert BFF `PatchInkomst` to backend `InkomstPatch` via `objectMapper.convertValue()` —
     `InkomstPatch` is a flat partial object with no discriminator.
  3. Build `Informationsutbyteshandelse`.
  4. Call `informationsutbyteClient.patchInkomst(individId, inkomstId, new PatchInkomstRequest(inkomstPatch, handelse))`.
     Backend returns 404 if inkomstId not found.
  5. Convert returned backend `Inkomst` to BFF `Inkomst` via `objectMapper.convertValue()`.
  6. Return 200 with the updated `Inkomst`.

  Run `mvn clean test`.

- [x] **8. Implement skapaPeriodisering (IUBFF-FR-04)**

  ## Design

  `skapaPeriodisering(UUID inkomstId, SkapaPeriodiseringRequest request)`:

  1. Look up individ UUID.
  2. Fetch individ via `getIndivid(individId)`, find inkomst by `inkomstId`.
  3. Convert BFF `NyPeriodisering` to backend `NyPeriodisering` via `objectMapper.convertValue()`.
  4. Append the new periodisering to the inkomst's periodisering list; build `InkomstPatch`
     with the updated list.
  5. Build `Informationsutbyteshandelse` and call `patchInkomst(individId, inkomstId, ...)`.
  6. Extract the newly created `Periodisering` from the returned inkomst; return 201 with it.

  Run `mvn clean test`.

- [x] **9. Implement patchPeriodisering (IUBFF-FR-05)**

  ## Design

  `patchPeriodisering(UUID inkomstId, UUID periodiseringId, PatchPeriodiseringRequest request)`:

  1. Look up individ UUID.
  2. Fetch individ via `getIndivid(individId)`, find inkomst by `inkomstId`.
  3. Find the periodisering by `periodiseringId` — 404 if absent.
  4. Apply `PatchPeriodisering` fields to the existing `Periodisering`.
  5. Replace it in the list; build `InkomstPatch` with the updated list.
  6. Build `Informationsutbyteshandelse` and call `patchInkomst(individId, inkomstId, ...)`.
  7. Return 200 with the updated `Periodisering` from the returned inkomst.

  Run `mvn clean test`.

- [x] **10. Add HealthCheckProducer (IUBFF-NFR-01)**

  ## Design

  `health/HealthCheckProducer.java`:

  ```java
  @Readiness @Produces
  HealthCheck individHealthCheck() {
      return UpstreamHealthCheck.fromConfig("individ", "quarkus.rest-client.individ.url", 2000);
  }

  @Readiness @Produces
  HealthCheck informationsutbyteHealthCheck() {
      return UpstreamHealthCheck.fromConfig(
              "informationsutbyte", "quarkus.rest-client.informationsutbyte.url", 2000);
  }
  ```

  Run `mvn clean test`.

- [x] **11. Integration tests — sokIndivid (IUBFF-NFR-02)**

  ## Design

  `InformationsutbyteBffControllerSokIndividTest.java` — `@QuarkusTest` with WireMock.

  | Test method | Scenario | Expected |
  |---|---|---|
  | `sokIndivid_returnsIndividMedInkomster` | individ 200 + informationsutbyte 200 | 200 with `individ.inkomster` |
  | `sokIndivid_returns404_whenIndividNotFound` | individ 404 | 404 |
  | `sokIndivid_returns400_whenIndividMissing` | no `individ` field | 400 |
  | `sokIndivid_returns502_whenIndividUnreachable` | individ unreachable | 502 |
  | `sokIndivid_returns502_whenInformationsutbyteUnreachable` | informationsutbyte unreachable | 502 |

  Run `mvn clean test`.

- [x] **12. Integration tests — skapaInkomst (IUBFF-NFR-02)**

  ## Design

  `InformationsutbyteBffControllerSkapaInkomstTest.java` — `@QuarkusTest` with WireMock.

  | Test method | Scenario | Expected |
  |---|---|---|
  | `skapaInkomst_returns201_onSuccess` | individ 200 + POST inkomst 201; response contains created inkomst | 201 |
  | `skapaInkomst_returns404_whenIndividNotFound` | individ sok 404 | 404 |
  | `skapaInkomst_returns400_whenRequiredFieldsMissing` | missing `orsak` | 400 |
  | `skapaInkomst_returns502_whenInformationsutbyteUnreachable` | informationsutbyte unreachable | 502 |

  Run `mvn clean test`.

- [x] **13. Integration tests — patchInkomst (IUBFF-NFR-02)**

  ## Design

  `InformationsutbyteBffControllerPatchInkomstTest.java` — `@QuarkusTest` with WireMock.

  | Test method | Scenario | Expected |
  |---|---|---|
  | `patchInkomst_returns200_onSuccess` | individ 200 + PATCH inkomst 200; response contains updated inkomst | 200 |
  | `patchInkomst_returns404_whenIndividNotFound` | individ sok 404 | 404 |
  | `patchInkomst_returns404_whenInkomstIdNotFound` | backend PATCH 404 | 404 |
  | `patchInkomst_returns400_whenRequiredFieldsMissing` | missing `orsak` | 400 |
  | `patchInkomst_returns502_whenInformationsutbyteUnreachable` | informationsutbyte unreachable | 502 |

  Run `mvn clean test`.

- [x] **14. Integration tests — skapaPeriodisering (IUBFF-NFR-02)**

  ## Design

  `InformationsutbyteBffControllerSkapaPeriodiseringTest.java` — `@QuarkusTest` with WireMock.

  | Test method | Scenario | Expected |
  |---|---|---|
  | `skapaPeriodisering_returns201_onSuccess` | individ 200 + GET individ 200 + PATCH inkomst 200; response contains created periodisering | 201 |
  | `skapaPeriodisering_returns404_whenIndividNotFound` | individ sok 404 | 404 |
  | `skapaPeriodisering_returns400_whenRequiredFieldsMissing` | missing `orsak` | 400 |
  | `skapaPeriodisering_returns502_whenInformationsutbyteUnreachable` | informationsutbyte unreachable | 502 |

  Run `mvn clean test`.

- [x] **15. Integration tests — patchPeriodisering (IUBFF-NFR-02)**

  ## Design

  `InformationsutbyteBffControllerPatchPeriodiseringTest.java` — `@QuarkusTest` with WireMock.

  | Test method | Scenario | Expected |
  |---|---|---|
  | `patchPeriodisering_returns200_onSuccess` | individ 200 + GET individ 200 + PATCH inkomst 200; response contains updated periodisering | 200 |
  | `patchPeriodisering_returns404_whenIndividNotFound` | individ sok 404 | 404 |
  | `patchPeriodisering_returns404_whenPeriodiseringIdNotFound` | periodiseringId absent in inkomst | 404 |
  | `patchPeriodisering_returns400_whenRequiredFieldsMissing` | missing `orsak` | 400 |
  | `patchPeriodisering_returns502_whenInformationsutbyteUnreachable` | informationsutbyte unreachable | 502 |

  Run `mvn clean test`.

- [ ] **16. Configure ILogg Kafka channel (IUBFF-FR-09)**

  ## Design

  Add to `src/main/resources/application.properties`:

  ```properties
  mp.messaging.outgoing.ilogg-event.connector=smallrye-kafka
  mp.messaging.outgoing.ilogg-event.topic=informationsaccess
  mp.messaging.outgoing.ilogg-event.value.serializer=io.quarkus.kafka.client.serialization.ObjectMapperSerializer
  ```

  Add to `src/test/resources/application.properties`:

  ```properties
  quarkus.kafka.devservices.enabled=false
  mp.messaging.outgoing.ilogg-event.connector=smallrye-in-memory
  ```

  `rimfrost-framework-bff` already provides `ILogg` / `ILoggKafkaClient` and the
  `quarkus-messaging-kafka` transitive dependency — no new Maven dependency needed.

  Run `mvn test-compile -q`.

- [ ] **17. Create InformationsaccessPublisher (IUBFF-FR-09.1–09.3)**

  ## Design

  Follows the reference pattern from `rimfrost-regel-rtf-manuell-bff` and siblings: the publisher
  receives the whole `BackendGetResponse` wrapper and extracts `data` and `informationsaccess`
  internally.

  `integration/InformationsaccessPublisher.java`:

  ```java
  @ApplicationScoped
  public class InformationsaccessPublisher {
      static final String KALLA = "rimfrost-service-informationsutbyte-bff";

      @Inject ILogg iLogg;
      @Inject ObjectMapper objectMapper;

      public void publish(BackendGetIndividResponse response) {
          var metadata = response.informationsaccess();
          var event = new InformationsaccessEvent();
          event.setId(UUID.randomUUID().toString());
          event.setTidpunkt(OffsetDateTime.now());
          event.setKalla(KALLA);
          // TODO(IUBFF-FR-09): handläggningsid source unclear — not in path like regel BFFs;
          // check if backend returns it in informationsaccess metadata or if a request header is needed.
          event.setHandlaggningId(null);
          event.setUppgiftId(metadata.getUppgiftId().toString());
          event.setAnvandare(toIdtyp(metadata.getAnvandare()));
          event.setVisadInformation(objectMapper.convertValue(response.data(), MAP_TYPE));
          try {
              iLogg.publish(event);
          } catch (ILoggException e) {
              throw new InformationsaccessPublishException("Kunde inte publicera informationsaccess-event", e);
          }
      }
  }
  ```

  Also create `integration/InformationsaccessPublishException.java` (RuntimeException).

  `integration/BackendGetIndividResponse.java` — record mirroring the backend wrapper:

  ```java
  public record BackendGetIndividResponse(IndividData data, BackendInformationsaccess informationsaccess) {}
  ```

  Adapt `InformationsutbyteClient.getIndivid(UUID)` to return `BackendGetIndividResponse`
  instead of bare `IndividData`.

  > **TODO:** `handläggningsid` source is unresolved. The endpoint `GET /individ/{individId}`
  > has no handläggningsid path parameter (unlike the regel BFFs). Leave `null` for now and
  > revisit when the informationsutbyte backend spec clarifies whether it is returned in the
  > informationsaccess metadata or expected via a request header.

  Run `mvn test-compile -q`.

- [ ] **18. Publish event in getIndivid and strip metadata (IUBFF-FR-09.1, 09.3, 09.5)**

  ## Design

  Modify `InformationsutbyteBffController.getIndivid(UUID individId)`:

  1. Call backend `informationsutbyteClient.getIndivid(individId)` → `BackendGetIndividResponse`
     wrapper with `data` and `informationsaccess`.
  2. Map `response.data()` inkomster to `IndividData` (existing mapper logic, now sourced from wrapper).
  3. Call `informationsaccessPublisher.publish(response)` — if this throws
     `InformationsaccessPublishException`, propagate as 500 without returning individdata (IUBFF-FR-09.5).
  4. Return `IndividData` (the wrapper is never forwarded to the frontend, IUBFF-FR-09.3).

  Run `mvn clean test`.

- [ ] **19. Integration tests — informationsaccess (IUBFF-FR-09, IUBFF-NFR-02)**

  ## Design

  `InformationsaccessPublisherTest.java` — unit test with mocked `ILogg`:

  - Verifies all event fields populated correctly from backend metadata.
  - Verifies `InformationsaccessPublishException` thrown when `ILogg` throws `ILoggException`.

  `InformationsaccessPublishFailureTest.java` — `@QuarkusTest` with mocked `ILogg`
  (`@InjectMock`) and WireMock:

  | Test method | Scenario | Expected |
  |---|---|---|
  | `getIndivid_returns500_whenEventPublishFails` | backend 200 but `ILogg` throws `ILoggException` | 500, no individdata in body |

  `InformationsutbyteBffControllerGetIndividTest.java` — extend existing test with
  `InMemoryConnector` (inject `@Connector("smallrye-in-memory")`):

  | Test method | Scenario | Expected |
  |---|---|---|
  | `getIndivid_returnsIndividData` (extend) | successful fetch | 200 + exactly 1 event on `ilogg-event` channel |
  | `getIndivid_doesNotPublishEvent_onFailure` | backend 404 | no event published |
  | `sokIndivid_doesNotPublishEvent` | successful sok | no event published |

  Run `mvn clean test`.

## Architectural layers

All new classes live in the BFF layer under `se.fk.github.informationsutbytebff`.
`rimfrost-framework-bff` is a shared BFF-layer library. The two REST clients are the integration
sub-layer. Backend model types must not appear in method signatures exposed to the presentation
layer — use `objectMapper.convertValue()` at the boundary.

## Definition of Done

- [ ] All three spec JARs built locally and installed to `~/.m2`
- [ ] All three spec JARs resolve in `mvn test-compile -q`
- [ ] Two REST client config keys in `application.properties`
- [ ] `IndividClient` and `InformationsutbyteClient` created
- [ ] `POST /individ/sok` returns 200 with `SokIndividResponse`
- [ ] `POST /individ/inkomster` returns 201 with created `Inkomst`
- [ ] `PATCH /individ/inkomster/{inkomstId}` returns 200 with updated `Inkomst`
- [ ] `POST /individ/inkomster/{inkomstId}/periodiseringar` returns 201 with created `Periodisering`
- [ ] `PATCH /individ/inkomster/{inkomstId}/periodiseringar/{periodiseringId}` returns 200 with updated `Periodisering`
- [ ] 404 from individ lookup propagates to client
- [ ] 404 from backend for missing inkomst/periodisering propagates to client
- [ ] `HealthCheckProducer` probes both backends
- [ ] All integration tests green (`mvn clean test`)
- [ ] `mvn spotless:apply` applied before commit
