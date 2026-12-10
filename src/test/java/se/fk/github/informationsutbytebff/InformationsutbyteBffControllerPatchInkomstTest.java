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
 * Component tests for {@code PATCH /individ/inkomster/{inkomstId}} (IUBFF-FR-03, IUBFF-NFR-02).
 */
@QuarkusTest
@QuarkusTestResource(IndividWireMockTestResource.class)
@QuarkusTestResource(InformationsutbyteWireMockTestResource.class)
class InformationsutbyteBffControllerPatchInkomstTest
{

   static final String INDIVID_UUID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
   static final String INKOMST_UUID = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
   static final String UPPGIFTSLAMNADE_TYP_ID = "11111111-1111-1111-1111-111111111111";
   static final String KANALTYP_ID = "22222222-2222-2222-2222-222222222222";

   static final String SOK_INDIVID_RESPONSE = """
         {"id": "%s"}
         """.formatted(INDIVID_UUID);

   /** Backend response from {@code PATCH /individ/{individId}/inkomst/{inkomstId}}. */
   static final String PATCH_INKOMST_RESPONSE = """
         {
           "typ": "KAPITAL",
           "id": "%s",
           "version": 2,
           "belopp": 20000.0,
           "datum": "2024-06-01",
           "from": "2024-06-01"
         }
         """.formatted(INKOMST_UUID);

   static final String PATCH_INKOMST_REQUEST = """
         {
           "individ": { "typId": "PNR", "varde": "19900101-1234" },
           "uppgiftslamnandeTypId": "%s",
           "kanaltypId": "%s",
           "orsak": "Uppdaterad inkomst",
           "inkomst": {
             "typ": "KAPITAL",
             "belopp": 20000.0,
             "datum": "2024-06-01",
             "from": "2024-06-01"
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
   @DisplayName("IUBFF-FR-03: uppdaterad inkomst returneras med status 200")
   void patchInkomst_returns200_onSuccess()
   {
      stubSokIndivid200();
      InformationsutbyteWireMockTestResource.getServer().stubFor(
            patch(urlEqualTo("/individ/" + INDIVID_UUID + "/inkomst/" + INKOMST_UUID))
                  .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(PATCH_INKOMST_RESPONSE)));

      given()
            .contentType(ContentType.JSON)
            .body(PATCH_INKOMST_REQUEST)
            .when()
            .patch("/individ/inkomster/" + INKOMST_UUID)
            .then()
            .statusCode(200)
            .body("id", equalTo(INKOMST_UUID))
            .body("typ", notNullValue())
            .body("belopp", equalTo(20000.0f));
   }

   @Test
   @DisplayName("IUBFF-FR-06.2: 404 från individ-tjänsten vidarebefordras till klienten")
   void patchInkomst_returns404_whenIndividNotFound()
   {
      IndividWireMockTestResource.getServer().stubFor(post(urlEqualTo("/individ/sok"))
            .willReturn(aResponse().withStatus(404)));

      given()
            .contentType(ContentType.JSON)
            .body(PATCH_INKOMST_REQUEST)
            .when()
            .patch("/individ/inkomster/" + INKOMST_UUID)
            .then()
            .statusCode(404);
   }

   @Test
   @DisplayName("IUBFF-FR-03.5: 404 från informationsutbyte-tjänsten vidarebefordras till klienten")
   void patchInkomst_returns404_whenInkomstIdNotFound()
   {
      stubSokIndivid200();
      InformationsutbyteWireMockTestResource.getServer().stubFor(
            patch(urlEqualTo("/individ/" + INDIVID_UUID + "/inkomst/" + INKOMST_UUID))
                  .willReturn(aResponse().withStatus(404)));

      given()
            .contentType(ContentType.JSON)
            .body(PATCH_INKOMST_REQUEST)
            .when()
            .patch("/individ/inkomster/" + INKOMST_UUID)
            .then()
            .statusCode(404);
   }

   @Test
   @DisplayName("IUBFF-FR-06.1: saknat obligatoriskt fält orsak returnerar 400")
   void patchInkomst_returns400_whenRequiredFieldsMissing()
   {
      given()
            .contentType(ContentType.JSON)
            .body("""
                  {
                    "individ": { "typId": "PNR", "varde": "19900101-1234" },
                    "uppgiftslamnandeTypId": "%s",
                    "kanaltypId": "%s",
                    "inkomst": {
                      "typ": "KAPITAL",
                      "belopp": 20000.0,
                      "datum": "2024-06-01",
                      "from": "2024-06-01"
                    }
                  }
                  """.formatted(UPPGIFTSLAMNADE_TYP_ID, KANALTYP_ID))
            .when()
            .patch("/individ/inkomster/" + INKOMST_UUID)
            .then()
            .statusCode(400);
   }

   @Test
   @DisplayName("IUBFF-FR-06.6: otillgänglig informationsutbyte-tjänst returnerar 502")
   void patchInkomst_returns502_whenInformationsutbyteUnreachable()
   {
      stubSokIndivid200();
      var server = InformationsutbyteWireMockTestResource.getServer();
      server.stop();
      try
      {
         given()
               .contentType(ContentType.JSON)
               .body(PATCH_INKOMST_REQUEST)
               .when()
               .patch("/individ/inkomster/" + INKOMST_UUID)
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
