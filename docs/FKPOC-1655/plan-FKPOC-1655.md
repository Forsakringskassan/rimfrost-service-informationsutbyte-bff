# Plan — FKPOC-1655: Hämta referensdata från rimfrost-adapter-referensdata

## Mål

Implementera fem referensdata-ändpunkter i BFF:en som delegerar rakt igenom till
`rimfrost-adapter-referensdata` (IUBFF-FR-10).

## Beroenden

| Artefakt | Version |
|---|---|
| `rimfrost-service-informationsutbyte-bff-openapi-jaxrs-spec` | `0.2.0` (server-side — innehåller `ReferensdataControllerApi`) |
| `rimfrost-service-referensdata-openapi-jaxrs-spec` | `1.1.4` (klient-side — innehåller `ReferensdataControllerApi` för anrop mot adapter) |

## Steg

- [x] **1. Uppdatera beroenden i pom.xml**
  - Bump BFF-spec från `0.1.1` → `0.2.0`
  - Lägg till `se.fk.rimfrost:rimfrost-service-referensdata-openapi-jaxrs-spec:1.1.4`
  - Lägg till `quarkus.index-dependency` för referensdata-spec i `application.properties`
  - Lägg till `GET` i `quarkus.http.cors.methods`
  - Verifiera med `mvn clean test`

- [x] **2. Skapa ReferensdataClient**
  - Ny fil: `src/main/java/.../integration/ReferensdataClient.java`
  - `@RegisterRestClient(configKey = "referensdata")`
  - Extend `se.fk.rimfrost.jaxrsspec.controllers.generatedsource.ReferensdataControllerApi`
    (från `rimfrost-service-referensdata-openapi-jaxrs-spec`)
  - Konfigurera `quarkus.rest-client.referensdata.url` i `application.properties`

- [x] **3. Skapa ReferensdataController**
  - Ny fil: `src/main/java/.../controller/ReferensdataController.java`
  - Implementerar `ReferensdataControllerApi` (från BFF-spec `0.2.0`)
  - Injicerar `@RestClient ReferensdataClient` och delegerar varje metod rakt igenom
  - Samma felhanteringsmönster som `InformationsutbyteBffController` (undantag → 502)
  - Verifiera med `mvn clean test`

- [x] **4. Skapa ReferensdataWireMockTestResource**
  - Ny fil: `src/test/java/.../ReferensdataWireMockTestResource.java`
  - Port `9193` (fritt port efter `9192` som används av informationsutbyte)
  - Mönster identiskt med `InformationsutbyteWireMockTestResource`

- [x] **5. Skapa komponenttest ReferensdataControllerTest**
  - Ny fil: `src/test/java/.../ReferensdataControllerTest.java`
  - Täcker per IUBFF-FR-10:
    - **IUBFF-FR-10.2**: 200 med lista av `Referensdata` för varje ändpunkt (ett test per typ)
    - **IUBFF-FR-10.3**: 502 när adapter inte svarar
  - Verifiera med `mvn clean test`
