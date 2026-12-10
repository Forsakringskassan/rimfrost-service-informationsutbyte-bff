package se.fk.github.informationsutbytebff;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

/**
 * Component tests for
 * {@code PATCH /individ/inkomster/{inkomstId}/periodiseringar/{periodiseringId}}
 * (IUBFF-FR-05, IUBFF-NFR-02).
 */
@QuarkusTest
@QuarkusTestResource(IndividWireMockTestResource.class)
@QuarkusTestResource(InformationsutbyteWireMockTestResource.class)
class InformationsutbyteBffControllerPatchPeriodiseringTest
{

   static final String INDIVID_UUID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
   static final String INKOMST_UUID = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
   static final String PERIODISERING_UUID = "cccccccc-cccc-cccc-cccc-cccccccccccc";
   static final String UPPGIFTSLAMNADE_TYP_ID = "11111111-1111-1111-1111-111111111111";
   static final String KANALTYP_ID = "22222222-2222-2222-2222-222222222222";

   static final String SOK_INDIVID_RESPONSE = """
         {"id": "%s"}
         """.formatted(INDIVID_UUID);

   static final String PATCH_PERIODISERING_RESPONSE = """
         {
           "id": "%s",
           "version": 2,
           "from": "2024-01-01",
           "tom": "2024-02-28",
           "summaForPeriod": 15000.0
         }
         """.formatted(PERIODISERING_UUID);

   static final String PATCH_PERIODISERING_REQUEST = """
         {
           "individ": { "typId": "PNR", "varde": "19900101-1234" },
           "uppgiftslamnandeTypId": "%s",
           "kanaltypId": "%s",
           "orsak": "Uppdaterad periodisering",
           "periodisering": {
             "from": "2024-01-01",
             "tom": "2024-02-28",
             "summaForPeriod": 15000.0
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
   @DisplayName("IUBFF-FR-05: uppdaterad periodisering returneras med status 200")
   void patchPeriodisering_returns200_onSuccess()
   {
      stubSokIndivid200();
      InformationsutbyteWireMockTestResource.getServer().stubFor(
            patch(urlEqualTo("/individ/" + INDIVID_UUID + "/inkomst/" + INKOMST_UUID
                  + "/periodisering/" + PERIODISERING_UUID))
                  .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(PATCH_PERIODISERING_RESPONSE)));

      given()
            .contentType(ContentType.JSON)
            .body(PATCH_PERIODISERING_REQUEST)
            .when()
            .patch("/individ/inkomster/" + INKOMST_UUID + "/periodiseringar/" + PERIODISERING_UUID)
            .then()
            .statusCode(200)
            .body("id", equalTo(PERIODISERING_UUID))
            .body("summaForPeriod", equalTo(15000.0f))
            .body("tom", notNullValue());
   }

   @Test
   @DisplayName("IUBFF-FR-06.2: 404 från individ-tjänsten vidarebefordras till klienten")
   void patchPeriodisering_returns404_whenIndividNotFound()
   {
      IndividWireMockTestResource.getServer().stubFor(post(urlEqualTo("/individ/sok"))
            .willReturn(aResponse().withStatus(404)));

      given()
            .contentType(ContentType.JSON)
            .body(PATCH_PERIODISERING_REQUEST)
            .when()
            .patch("/individ/inkomster/" + INKOMST_UUID + "/periodiseringar/" + PERIODISERING_UUID)
            .then()
            .statusCode(404);
   }

   @Test
   @DisplayName("IUBFF-FR-05.5: periodisering med okänt id returnerar 404 från backend")
   void patchPeriodisering_returns404_whenPeriodiseringIdNotFound()
   {
      stubSokIndivid200();
      var unknownId = "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee";
      InformationsutbyteWireMockTestResource.getServer().stubFor(
            patch(urlEqualTo("/individ/" + INDIVID_UUID + "/inkomst/" + INKOMST_UUID
                  + "/periodisering/" + unknownId))
                  .willReturn(aResponse().withStatus(404)));

      given()
            .contentType(ContentType.JSON)
            .body(PATCH_PERIODISERING_REQUEST)
            .when()
            .patch("/individ/inkomster/" + INKOMST_UUID + "/periodiseringar/" + unknownId)
            .then()
            .statusCode(404);
   }

   @Test
   @DisplayName("IUBFF-FR-06.1: saknat obligatoriskt fält orsak returnerar 400")
   void patchPeriodisering_returns400_whenRequiredFieldsMissing()
   {
      given()
            .contentType(ContentType.JSON)
            .body("""
                  {
                    "individ": { "typId": "PNR", "varde": "19900101-1234" },
                    "uppgiftslamnandeTypId": "%s",
                    "kanaltypId": "%s",
                    "periodisering": {
                      "from": "2024-01-01",
                      "tom": "2024-02-28",
                      "summaForPeriod": 15000.0
                    }
                  }
                  """.formatted(UPPGIFTSLAMNADE_TYP_ID, KANALTYP_ID))
            .when()
            .patch("/individ/inkomster/" + INKOMST_UUID + "/periodiseringar/" + PERIODISERING_UUID)
            .then()
            .statusCode(400);
   }

   @Test
   @DisplayName("IUBFF-FR-06.6: otillgänglig informationsutbyte-tjänst returnerar 502")
   void patchPeriodisering_returns502_whenInformationsutbyteUnreachable()
   {
      stubSokIndivid200();
      var server = InformationsutbyteWireMockTestResource.getServer();
      server.stop();
      try
      {
         given()
               .contentType(ContentType.JSON)
               .body(PATCH_PERIODISERING_REQUEST)
               .when()
               .patch("/individ/inkomster/" + INKOMST_UUID + "/periodiseringar/" + PERIODISERING_UUID)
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
