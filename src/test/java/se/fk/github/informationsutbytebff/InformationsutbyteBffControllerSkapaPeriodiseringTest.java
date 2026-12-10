package se.fk.github.informationsutbytebff;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

/**
 * Component tests for {@code POST /individ/inkomster/{inkomstId}/periodiseringar}
 * (IUBFF-FR-04, IUBFF-NFR-02).
 */
@QuarkusTest
@QuarkusTestResource(IndividWireMockTestResource.class)
@QuarkusTestResource(InformationsutbyteWireMockTestResource.class)
class InformationsutbyteBffControllerSkapaPeriodiseringTest
{

   static final String INDIVID_UUID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
   static final String INKOMST_UUID = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
   static final String PERIODISERING_UUID = "dddddddd-dddd-dddd-dddd-dddddddddddd";
   static final String UPPGIFTSLAMNADE_TYP_ID = "11111111-1111-1111-1111-111111111111";
   static final String KANALTYP_ID = "22222222-2222-2222-2222-222222222222";

   static final String SOK_INDIVID_RESPONSE = """
         {"id": "%s"}
         """.formatted(INDIVID_UUID);

   static final String POST_PERIODISERING_RESPONSE = """
         {
           "id": "%s",
           "version": 1,
           "from": "2024-02-01",
           "tom": "2024-02-29",
           "summaForPeriod": 12500.0
         }
         """.formatted(PERIODISERING_UUID);

   static final String SKAPA_PERIODISERING_REQUEST = """
         {
           "individ": { "typId": "PNR", "varde": "19900101-1234" },
           "uppgiftslamnandeTypId": "%s",
           "kanaltypId": "%s",
           "orsak": "Ny periodisering",
           "periodisering": {
             "from": "2024-02-01",
             "tom": "2024-02-29",
             "summaForPeriod": 12500.0
           }
         }
         """.formatted(UPPGIFTSLAMNADE_TYP_ID, KANALTYP_ID);

   @BeforeEach
   void setUp()
   {
      IndividWireMockTestResource.getServer().resetAll();
      InformationsutbyteWireMockTestResource.getServer().resetAll();
   }

   @Test
   @DisplayName("IUBFF-FR-04: skapad periodisering returneras med status 201")
   void skapaPeriodisering_returns201_onSuccess()
   {
      stubSokIndivid200();
      InformationsutbyteWireMockTestResource.getServer().stubFor(
            post(urlEqualTo("/individ/" + INDIVID_UUID + "/inkomst/" + INKOMST_UUID + "/periodisering"))
                  .willReturn(aResponse()
                        .withStatus(201)
                        .withHeader("Content-Type", "application/json")
                        .withBody(POST_PERIODISERING_RESPONSE)));

      given()
            .contentType(ContentType.JSON)
            .body(SKAPA_PERIODISERING_REQUEST)
            .when()
            .post("/individ/inkomster/" + INKOMST_UUID + "/periodiseringar")
            .then()
            .statusCode(201)
            .body("id", equalTo(PERIODISERING_UUID))
            .body("from", notNullValue())
            .body("summaForPeriod", equalTo(12500.0f));
   }

   @Test
   @DisplayName("IUBFF-FR-06.2: 404 från individ-tjänsten vidarebefordras till klienten")
   void skapaPeriodisering_returns404_whenIndividNotFound()
   {
      IndividWireMockTestResource.getServer().stubFor(post(urlEqualTo("/individ/sok"))
            .willReturn(aResponse().withStatus(404)));

      given()
            .contentType(ContentType.JSON)
            .body(SKAPA_PERIODISERING_REQUEST)
            .when()
            .post("/individ/inkomster/" + INKOMST_UUID + "/periodiseringar")
            .then()
            .statusCode(404);
   }

   @Test
   @DisplayName("IUBFF-FR-06.1: saknat obligatoriskt fält orsak returnerar 400")
   void skapaPeriodisering_returns400_whenRequiredFieldsMissing()
   {
      given()
            .contentType(ContentType.JSON)
            .body("""
                  {
                    "individ": { "typId": "PNR", "varde": "19900101-1234" },
                    "uppgiftslamnandeTypId": "%s",
                    "kanaltypId": "%s",
                    "periodisering": {
                      "from": "2024-02-01",
                      "tom": "2024-02-29",
                      "summaForPeriod": 12500.0
                    }
                  }
                  """.formatted(UPPGIFTSLAMNADE_TYP_ID, KANALTYP_ID))
            .when()
            .post("/individ/inkomster/" + INKOMST_UUID + "/periodiseringar")
            .then()
            .statusCode(400);
   }

   @Test
   @DisplayName("IUBFF-FR-06.3: 404 från informationsutbyte-tjänsten vidarebefordras till klienten")
   void skapaPeriodisering_returns404_whenInkomstNotFound()
   {
      stubSokIndivid200();
      InformationsutbyteWireMockTestResource.getServer().stubFor(
            post(urlEqualTo("/individ/" + INDIVID_UUID + "/inkomst/" + INKOMST_UUID + "/periodisering"))
                  .willReturn(aResponse().withStatus(404)));

      given()
            .contentType(ContentType.JSON)
            .body(SKAPA_PERIODISERING_REQUEST)
            .when()
            .post("/individ/inkomster/" + INKOMST_UUID + "/periodiseringar")
            .then()
            .statusCode(404);
   }

   @Test
   @DisplayName("IUBFF-FR-06.6: otillgänglig informationsutbyte-tjänst returnerar 502")
   void skapaPeriodisering_returns502_whenInformationsutbyteUnreachable()
   {
      stubSokIndivid200();
      var server = InformationsutbyteWireMockTestResource.getServer();
      server.stop();
      try
      {
         given()
               .contentType(ContentType.JSON)
               .body(SKAPA_PERIODISERING_REQUEST)
               .when()
               .post("/individ/inkomster/" + INKOMST_UUID + "/periodiseringar")
               .then()
               .statusCode(502);
      }
      finally
      {
         server.start();
      }
   }

   private static void stubSokIndivid200()
   {
      IndividWireMockTestResource.getServer().stubFor(post(urlEqualTo("/individ/sok"))
            .willReturn(aResponse()
                  .withHeader("Content-Type", "application/json")
                  .withBody(SOK_INDIVID_RESPONSE)));
   }
}
