# Krav — rimfrost-service-informationsutbyte-bff (IUBFF)

## Bakgrund och syfte

BFF:en är mellanlagret mellan mikrofrontenden `rimfrost-service-informationsutbyte-fe` och
backend-tjänsterna `rimfrost-service-individ` och `rimfrost-service-informationsutbyte`. Den
exponerar ett förenklat API (spec i `rimfrost-service-informationsutbyte-bff-openapi`) och
koordinerar anrop mot de två backend-tjänsterna.

---

## Intressenter och aktörer

| Aktör | Roll |
|---|---|
| `rimfrost-service-informationsutbyte-fe` | Anropar BFF:en |
| `rimfrost-service-individ` | Slår upp individens UUID utifrån en identifierare |
| `rimfrost-service-informationsutbyte` | Hämtar och uppdaterar individdata |
| `rimfrost-adapter-referensdata` | Tillhandahåller referensdata (idtyper, kanaltyper m.fl.) |

---

## Specifikationer och beroenden

| Roll | Spec-repo | Maven-koordinater |
|---|---|---|
| BFF-API (server-sida) | `rimfrost-service-informationsutbyte-bff-openapi` | `se.fk.rimfrost.service.informationsutbyte.bff:rimfrost-service-informationsutbyte-bff-openapi-jaxrs-spec:0.2.0` |
| Individ-klient | `rimfrost-service-individ-openapi` | `se.fk.rimfrost.api.individ:rimfrost-individ-api-jaxrs-spec:1.0.4` |
| Informationsutbyte-klient | `rimfrost-service-informationsutbyte-openapi` | `se.fk.rimfrost.informationsutbyte:rimfrost-service-informationsutbyte-openapi-jaxrs-spec:0.0.3` |
| Referensdata-klient | `rimfrost-service-referensdata-openapi` | `se.fk.rimfrost:rimfrost-service-referensdata-openapi-jaxrs-spec:1.1.4` |

---

## Funktionella krav

### IUBFF-FR-01 — Sök individ

- **IUBFF-FR-01.1** BFF:en ska ta emot `POST /individ/sok` med en individidentifierare
  (`Idtyp` med fälten `typId` och `varde`) och returnera individens UUID i `SokIndividResponse`
  (`{ id: UUID }`).
- **IUBFF-FR-01.2** BFF:en ska slå upp individens UUID genom att anropa `POST /individ/sok` på
  `rimfrost-service-individ` med `typId` och `varde`. Svaret är individens UUID.

### IUBFF-FR-02 — Hämta individdata

- **IUBFF-FR-02.1** BFF:en ska ta emot `GET /individ/{individId}` och returnera individens data
  (inklusive inkomster) i `IndividData`.
- **IUBFF-FR-02.2** BFF:en ska anropa `GET /individ/{individId}` på
  `rimfrost-service-informationsutbyte` och mappa inkomsterna till BFF-modellen
  (`IndividData.inkomster`).

### IUBFF-FR-03 — Skapa inkomst

- **IUBFF-FR-03.1** BFF:en ska ta emot `POST /individ/{individId}/inkomster` med en ny inkomst
  (`NyInkomst` med `typ`, `belopp`, `datum` och `from`) och fälten `uppgiftslamnandeTypId` (UUID),
  `kanaltypId` (UUID) och `orsak` (sträng) från `SkapaInkomstRequest`.
- **IUBFF-FR-03.2** BFF:en ska anropa `POST /individ/{individId}/inkomst` på
  `rimfrost-service-informationsutbyte` med en `PostInkomstRequest` innehållande den nya inkomsten
  (`NyInkomst`) och en `Informationsutbyteshandelse` med `uppgiftslamnandeTypId`, `kanaltypId` och
  `orsak`. Backend-tjänsten tilldelar `id` och `version` samt sätter `handelsedatum` internt.
- **IUBFF-FR-03.3** BFF:en ska svara 201 med den skapade `Inkomst` (inklusive tilldelat `id` och
  `version`) som returnerats av backend-tjänsten.

### IUBFF-FR-04 — Uppdatera inkomst

- **IUBFF-FR-04.1** BFF:en ska ta emot `PATCH /individ/{individId}/inkomster/{inkomstId}` med en
  inkomst för uppdatering (`PatchInkomst` med `typ`, `belopp`, `datum` och `from`) och fälten
  `uppgiftslamnandeTypId` (UUID), `kanaltypId` (UUID) och `orsak` (sträng) från
  `PatchInkomstRequest`.
- **IUBFF-FR-04.2** BFF:en ska anropa `PATCH /individ/{individId}/inkomst/{inkomstId}` på
  `rimfrost-service-informationsutbyte` med en `PatchInkomstRequest` innehållande ett
  `InkomstPatch`-objekt och en `Informationsutbyteshandelse`. `handelsedatum` sätts av
  backend-tjänsten internt.
- **IUBFF-FR-04.3** BFF:en ska svara 200 med den uppdaterade `Inkomst` som returnerats av
  backend-tjänsten.
- **IUBFF-FR-04.4** Om ingen inkomst med matchande `inkomstId` finns ska backend-tjänsten svara
  404 vilket BFF:en vidarebefordrar till klienten.

### IUBFF-FR-05 — Skapa periodisering

- **IUBFF-FR-05.1** BFF:en ska ta emot
  `POST /individ/{individId}/inkomster/{inkomstId}/periodiseringar` med en ny periodisering
  (`NyPeriodisering` med `from`, `tom` och `summaForPeriod`) och fälten
  `uppgiftslamnandeTypId` (UUID), `kanaltypId` (UUID) och `orsak` (sträng) från
  `SkapaPeriodiseringRequest`.
- **IUBFF-FR-05.2** BFF:en ska anropa
  `POST /individ/{individId}/inkomst/{inkomstId}/periodisering` på
  `rimfrost-service-informationsutbyte` med en `PostPeriodiseringRequest` innehållande den nya
  periodiseringen (`NyPeriodisering`) och en `Informationsutbyteshandelse`. Backend-tjänsten
  tilldelar `id` och `version` samt sätter `handelsedatum` internt.
- **IUBFF-FR-05.3** BFF:en ska svara 201 med den skapade `Periodisering` (inklusive tilldelat
  `id` och `version`) som returnerats av backend-tjänsten.

### IUBFF-FR-06 — Uppdatera periodisering

- **IUBFF-FR-06.1** BFF:en ska ta emot
  `PATCH /individ/{individId}/inkomster/{inkomstId}/periodiseringar/{periodiseringId}` med en
  periodisering för uppdatering (`PatchPeriodisering`) och fälten `uppgiftslamnandeTypId` (UUID),
  `kanaltypId` (UUID) och `orsak` (sträng) från `PatchPeriodiseringRequest`.
- **IUBFF-FR-06.2** BFF:en ska anropa
  `PATCH /individ/{individId}/inkomst/{inkomstId}/periodisering/{periodiseringId}` på
  `rimfrost-service-informationsutbyte` med en `PatchPeriodiseringRequest` innehållande ett
  `PeriodiseringPatch`-objekt och en `Informationsutbyteshandelse`. `handelsedatum` sätts av
  backend-tjänsten internt.
- **IUBFF-FR-06.3** BFF:en ska svara 200 med den uppdaterade `Periodisering` som returnerats av
  backend-tjänsten.
- **IUBFF-FR-06.4** Om ingen periodisering med matchande `periodiseringId` finns ska
  backend-tjänsten svara 404 vilket BFF:en vidarebefordrar till klienten.

### IUBFF-FR-07 — Validering och felhantering

- **IUBFF-FR-07.1** BFF:en ska svara 400 utan att anropa backend-tjänsterna när obligatoriska fält
  saknas i request-bodyn (t.ex. `typId`, `varde` för sök-ändpunkten; `uppgiftslamnandeTypId`,
  `kanaltypId`, `orsak` för mutationsändpunkterna).
- **IUBFF-FR-07.2** Om `rimfrost-service-individ` svarar 404 ska BFF:en vidarebefordra 404 till
  klienten (gäller `POST /individ/sok`).
- **IUBFF-FR-07.3** Om `rimfrost-service-informationsutbyte` svarar 404 ska BFF:en vidarebefordra
  404 till klienten.
- **IUBFF-FR-07.4** Övriga fel från backend-tjänsterna ska ge ett enhetligt felsvar
  (`ErrorResponse` med fältet `error`) utan interna feldetaljer.
- **IUBFF-FR-07.5** Om en backend-tjänst inte går att nå ska BFF:en svara 502.

### IUBFF-FR-08 — Autentisering

- **IUBFF-FR-08.1** Alla anrop till BFF:en kräver en giltig Bearer-token (JWT) i
  `Authorization`-headern.
- **IUBFF-FR-08.2** BFF:en ska vidarebefordra `Authorization`-headern till backend-tjänsterna.
- **IUBFF-FR-08.3** BFF:en ska svara 401 om token saknas och 403 om behörighet nekas.

### IUBFF-FR-10 — Hämta referensdata

- **IUBFF-FR-10.1** BFF:en ska exponera följande referensdata-ändpunkter och delegera varje anrop
  rakt igenom till `rimfrost-adapter-referensdata` utan transformation:
  - `GET /referensdata/idtyp` → `GET /idtyp`
  - `GET /referensdata/yrkandestatus` → `GET /yrkandestatus`
  - `GET /referensdata/avsiktstyp` → `GET /avsiktstyp`
  - `GET /referensdata/kanaltyp` → `GET /kanaltyp`
  - `GET /referensdata/uppgiftlamnandetyp` → `GET /uppgiftlamnandetyp`
- **IUBFF-FR-10.2** Varje ändpunkt ska svara 200 med en lista av `Referensdata`
  (`{ id: UUID, kod: String, namn: String }`).
- **IUBFF-FR-10.3** Om `rimfrost-adapter-referensdata` inte går att nå ska BFF:en svara 502.
- **IUBFF-FR-10.4** Ändpunkterna kräver en giltig Bearer-token (IUBFF-FR-08).

---

## Icke-funktionella krav

### IUBFF-NFR-01 — Driftbarhet

- **IUBFF-NFR-01.1** BFF:en ska exponera en hälsoändpunkt via Quarkus SmallRye Health (`/q/health`).
- **IUBFF-NFR-01.2** Readiness-kontrollen ska verifiera att båda backend-tjänsterna går att nå.

### IUBFF-NFR-02 — Testbarhet

- **IUBFF-NFR-02.1** Varje ändpunkt ska ha integrationstester mot simulerade backend-tjänster
  (WireMock) som täcker normalfall, valideringsfel och fel från backend-tjänsterna.

---

## API-översikt

| Metod | BFF-sökväg | Anrop mot backend-tjänsterna | Svar | Beskrivning |
|---|---|---|---|---|
| POST | `/individ/sok` | individ: `POST /individ/sok` | 200 `SokIndividResponse` | Söker upp individens UUID |
| GET | `/individ/{individId}` | informationsutbyte: `GET /individ/{individId}` | 200 `IndividData` | Hämtar individens data och inkomster |
| POST | `/individ/{individId}/inkomster` | informationsutbyte: `POST /individ/{individId}/inkomst` | 201 `Inkomst` | Skapar en ny inkomst |
| PATCH | `/individ/{individId}/inkomster/{inkomstId}` | informationsutbyte: `PATCH /individ/{individId}/inkomst/{inkomstId}` | 200 `Inkomst` | Uppdaterar fält på en inkomst |
| POST | `/individ/{individId}/inkomster/{inkomstId}/periodiseringar` | informationsutbyte: `POST /individ/{individId}/inkomst/{inkomstId}/periodisering` | 201 `Periodisering` | Skapar en ny periodisering |
| PATCH | `/individ/{individId}/inkomster/{inkomstId}/periodiseringar/{periodiseringId}` | informationsutbyte: `PATCH /individ/{individId}/inkomst/{inkomstId}/periodisering/{periodiseringId}` | 200 `Periodisering` | Uppdaterar en periodisering |
| GET | `/referensdata/idtyp` | referensdata: `GET /idtyp` | 200 `List<Referensdata>` | Hämtar idtyper |
| GET | `/referensdata/yrkandestatus` | referensdata: `GET /yrkandestatus` | 200 `List<Referensdata>` | Hämtar yrkandestatus |
| GET | `/referensdata/avsiktstyp` | referensdata: `GET /avsiktstyp` | 200 `List<Referensdata>` | Hämtar avsiktstyper |
| GET | `/referensdata/kanaltyp` | referensdata: `GET /kanaltyp` | 200 `List<Referensdata>` | Hämtar kanaltyper |
| GET | `/referensdata/uppgiftlamnandetyp` | referensdata: `GET /uppgiftlamnandetyp` | 200 `List<Referensdata>` | Hämtar uppgiftlämnandetyper |

---
