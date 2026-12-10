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

---

## Specifikationer och beroenden

| Roll | Spec-repo | Maven-koordinater |
|---|---|---|
| BFF-API (server-sida) | `rimfrost-service-informationsutbyte-bff-openapi` | `se.fk.rimfrost.service.informationsutbyte.bff:rimfrost-service-informationsutbyte-bff-openapi-jaxrs-spec:0.0.0` |
| Individ-klient | `rimfrost-service-individ-openapi` ⚠ PR #4 ej mergad | `se.fk.rimfrost.api.individ:rimfrost-individ-api-jaxrs-spec:1.0.2` |
| Informationsutbyte-klient | `rimfrost-service-informationsutbyte-openapi` | `se.fk.rimfrost.informationsutbyte:rimfrost-service-informationsutbyte-openapi-jaxrs-spec:0.0.3-SNAPSHOT` |

---

## Funktionella krav

### IUBFF-FR-01 — Hämta individ

- **IUBFF-FR-01.1** BFF:en ska ta emot `POST /individ/sok` med en individidentifierare
  (`SokIndividRequest.individ` med fälten `typId` och `varde`) och returnera individens data
  (inklusive inkomster) i `SokIndividResponse`.
- **IUBFF-FR-01.2** BFF:en ska slå upp individens UUID genom att anropa `POST /individ/sok` på
  `rimfrost-service-individ` med `SokIndividRequest.individ` (`typId`/`varde`).
  Svaret är individens UUID och används i efterföljande anrop.
- **IUBFF-FR-01.3** BFF:en ska hämta individens data, inklusive inkomster, via
  `GET /individ/{id}` på `rimfrost-service-informationsutbyte`.
- **IUBFF-FR-01.4** BFF:en ska returnera individens inkomster från backend-svaret som
  `SokIndividResponse.individ.inkomster`.

### IUBFF-FR-02 — Skapa inkomst

- **IUBFF-FR-02.1** BFF:en ska ta emot `POST /individ/inkomster` med en individidentifierare,
  en ny inkomst (`NyInkomst` med `typ`, `belopp`, `datum` och `from`) och fälten `uppgiftslamnandeTypId` (UUID),
  `kanaltypId` (UUID) och `orsak` (sträng) från `SkapaInkomstRequest`.
- **IUBFF-FR-02.2** BFF:en ska slå upp individens UUID via `rimfrost-service-individ` på samma
  sätt som i IUBFF-FR-01.2.
- **IUBFF-FR-02.3** BFF:en ska anropa `POST /individ/{individId}/inkomst` på
  `rimfrost-service-informationsutbyte` med en `PostInkomstRequest` innehållande den nya inkomsten
  (`NyInkomst`) och en `Informationsutbyteshandelse` med `uppgiftslamnandeTypId`, `kanaltypId` och
  `orsak`. Backend-tjänsten tilldelar `id` och `version` samt sätter `handelsedatum` internt.
- **IUBFF-FR-02.4** BFF:en ska svara 201 med den skapade `Inkomst` (inklusive tilldelat `id` och
  `version`) som returnerats av backend-tjänsten.

### IUBFF-FR-03 — Uppdatera inkomst

- **IUBFF-FR-03.1** BFF:en ska ta emot `PATCH /individ/inkomster/{inkomstId}` med en
  individidentifierare, en inkomst för uppdatering (`PatchInkomst` med `typ`, `belopp`, `datum` och `from`) och
  fälten `uppgiftslamnandeTypId` (UUID), `kanaltypId` (UUID) och `orsak` (sträng) från
  `PatchInkomstRequest`.
- **IUBFF-FR-03.2** BFF:en ska slå upp individens UUID via `rimfrost-service-individ` på samma
  sätt som i IUBFF-FR-01.2.
- **IUBFF-FR-03.3** BFF:en ska anropa `PATCH /individ/{individId}/inkomst/{inkomstId}` på
  `rimfrost-service-informationsutbyte` med en `PatchInkomstRequest` innehållande ett
  `InkomstPatch`-objekt och en `Informationsutbyteshandelse`. BFF:en ska bygga `InkomstPatch`
  från fälten i `PatchInkomstRequest.inkomst`. `handelsedatum` sätts av backend-tjänsten internt.
  `mottagare` härleds ur Authorization-headern av backend-tjänsten.
- **IUBFF-FR-03.4** BFF:en ska svara 200 med den uppdaterade `Inkomst` som returnerats av
  backend-tjänsten.
- **IUBFF-FR-03.5** Om ingen inkomst med matchande `inkomstId` finns ska backend-tjänsten svara
  404 vilket BFF:en vidarebefordrar till klienten.

### IUBFF-FR-04 — Skapa periodisering

- **IUBFF-FR-04.1** BFF:en ska ta emot `POST /individ/inkomster/{inkomstId}/periodiseringar` med
  en individidentifierare, en ny periodisering (`NyPeriodisering` med `from`, `tom` och
  `summaForPeriod`) och fälten `uppgiftslamnandeTypId` (UUID), `kanaltypId` (UUID) och `orsak`
  (sträng) från `SkapaPeriodiseringRequest`.
- **IUBFF-FR-04.2** BFF:en ska slå upp individens UUID via `rimfrost-service-individ` på samma
  sätt som i IUBFF-FR-01.2.
- **IUBFF-FR-04.3** BFF:en ska anropa `POST /individ/{individId}/inkomst/{inkomstId}/periodisering`
  på `rimfrost-service-informationsutbyte` med en `PostPeriodiseringRequest` innehållande den nya
  periodiseringen (`NyPeriodisering`) och en `Informationsutbyteshandelse`. Backend-tjänsten
  tilldelar `id` och `version` samt sätter `handelsedatum` internt.
- **IUBFF-FR-04.4** BFF:en ska svara 201 med den skapade `Periodisering` (inklusive tilldelat
  `id` och `version`) som returnerats av backend-tjänsten.

### IUBFF-FR-05 — Uppdatera periodisering

- **IUBFF-FR-05.1** BFF:en ska ta emot
  `PATCH /individ/inkomster/{inkomstId}/periodiseringar/{periodiseringId}` med en
  individidentifierare, en periodisering för uppdatering (`PatchPeriodisering`) och fälten
  `uppgiftslamnandeTypId` (UUID), `kanaltypId` (UUID) och `orsak` (sträng) från
  `PatchPeriodiseringRequest`.
- **IUBFF-FR-05.2** BFF:en ska slå upp individens UUID via `rimfrost-service-individ` på samma
  sätt som i IUBFF-FR-01.2.
- **IUBFF-FR-05.3** BFF:en ska anropa
  `PATCH /individ/{individId}/inkomst/{inkomstId}/periodisering/{periodiseringId}` på
  `rimfrost-service-informationsutbyte` med en `PatchPeriodiseringRequest` innehållande ett
  `PeriodiseringPatch`-objekt och en `Informationsutbyteshandelse`. `handelsedatum` sätts av
  backend-tjänsten internt.
- **IUBFF-FR-05.4** BFF:en ska svara 200 med den uppdaterade `Periodisering` som returnerats av
  backend-tjänsten.
- **IUBFF-FR-05.5** Om ingen periodisering med matchande `periodiseringId` finns ska
  backend-tjänsten svara 404 vilket BFF:en vidarebefordrar till klienten.

### IUBFF-FR-06 — Validering och felhantering

- **IUBFF-FR-06.1** BFF:en ska svara 400 utan att anropa backend-tjänsterna när obligatoriska fält
  saknas i request-bodyn (t.ex. `individ`, `typId`, `varde`, `uppgiftslamnandeTypId`,
  `kanaltypId`, `orsak`).
- **IUBFF-FR-06.2** Om `rimfrost-service-individ` svarar 404 ska BFF:en vidarebefordra 404 till
  klienten.
- **IUBFF-FR-06.3** Om `rimfrost-service-informationsutbyte` svarar 404 (t.ex. inkomst saknas)
  ska BFF:en vidarebefordra 404 till klienten.
- **IUBFF-FR-06.4** ⚠ Fråga: Backend `InkomstPatch` har inget `version`-fält — optimistisk
  låsning verkar inte tillämpas på PATCH-ändpunkten. Bekräfta med backend-teamet om 409
  (versionskonflikt) fortfarande är ett möjligt svar och om det ska vidarebefordras.
- **IUBFF-FR-06.5** Övriga fel från backend-tjänsterna ska ge ett enhetligt felsvar
  (`ErrorResponse` med fältet `error`) utan interna feldetaljer.
- **IUBFF-FR-06.6** Om en backend-tjänst inte går att nå ska BFF:en svara 502.

### IUBFF-FR-07 — Autentisering

- **IUBFF-FR-07.1** Alla anrop till BFF:en kräver en giltig Bearer-token (JWT) i
  `Authorization`-headern.
- **IUBFF-FR-07.2** BFF:en ska vidarebefordra `Authorization`-headern till backend-tjänsterna.
- **IUBFF-FR-07.3** BFF:en ska svara 401 om token saknas och 403 om behörighet nekas.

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
| POST | `/individ/sok` | individ: `POST /individ/sok` → informationsutbyte: `GET /individ/{id}` | 200 `SokIndividResponse` | Hämtar individens data och inkomster |
| POST | `/individ/inkomster` | individ: `POST /individ/sok` → informationsutbyte: `POST /individ/{id}/inkomst` | 201 `Inkomst` | Skapar en ny inkomst |
| PATCH | `/individ/inkomster/{inkomstId}` | individ: `POST /individ/sok` → informationsutbyte: `PATCH /individ/{id}/inkomst/{inkomstId}` | 200 `Inkomst` | Uppdaterar fält på en inkomst |
| POST | `/individ/inkomster/{inkomstId}/periodiseringar` | individ: `POST /individ/sok` → informationsutbyte: `POST /individ/{id}/inkomst/{inkomstId}/periodisering` | 201 `Periodisering` | Skapar en ny periodisering |
| PATCH | `/individ/inkomster/{inkomstId}/periodiseringar/{periodiseringId}` | individ: `POST /individ/sok` → informationsutbyte: `PATCH /individ/{id}/inkomst/{inkomstId}/periodisering/{periodiseringId}` | 200 `Periodisering` | Uppdaterar en periodisering |

---
