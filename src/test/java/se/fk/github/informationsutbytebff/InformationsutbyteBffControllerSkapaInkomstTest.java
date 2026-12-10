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
 * Component tests for {@code POST /individ/inkomster} (IUBFF-FR-02, IUBFF-NFR-02).
 */
@QuarkusTest
@QuarkusTestResource(IndividWireMockTestResource.class)
@QuarkusTestResource(InformationsutbyteWireMockTestResource.class)
class InformationsutbyteBffControllerSkapaInkomstTest
{

   static final String INDIVID_UUID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
   static final String INKOMST_UUID = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
   static final String UPPGIFTSLAMNADE_TYP_ID = "11111111-1111-1111-1111-111111111111";
   static final String KANALTYP_ID = "22222222-2222-2222-2222-222222222222";

   static final String SOK_INDIVID_RESPONSE = """
         {"id": "%s"}
         """.formatted(INDIVID_UUID);

   /** Backend response from {@code POST /individ/{individId}/inkomst}. */
   static final String POST_INKOMST_RESPONSE = """
         {
           "typ": "KAPITAL",
           "id": "%s",
           "version": 1,
           "belopp": 10000.0,
           "datum": "2024-06-01",
           "from": "2024-06-01"
         }
         """.formatted(INKOMST_UUID);

   static final String SKAPA_INKOMST_REQUEST = """
         {
           "individ": { "typId": "PNR", "varde": "19900101-1234" },
           "uppgiftslamnandeTypId": "%s",
           "kanaltypId": "%s",
           "orsak": "Ny inkomst",
           "inkomst": {
             "typ": "KAPITAL",
             "belopp": 10000.0,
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
   @DisplayName("IUBFF-FR-02: skapad inkomst returneras med status 201")
   void skapaInkomst_returns201_onSuccess()
   {
      stubSokIndivid200();
      InformationsutbyteWireMockTestResource.getServer().stubFor(
            post(urlEqualTo("/individ/" + INDIVID_UUID + "/inkomst"))
                  .willReturn(aResponse()
                        .withStatus(201)
                        .withHeader("Content-Type", "application/json")
                        .withBody(POST_INKOMST_RESPONSE)));

      given()
            .contentType(ContentType.JSON)
            .body(SKAPA_INKOMST_REQUEST)
            .when()
            .post("/individ/inkomster")
            .then()
            .statusCode(201)
            .body("id", equalTo(INKOMST_UUID))
            .body("typ", notNullValue());
   }

   @Test
   @DisplayName("IUBFF-FR-06.2: 404 från individ-tjänsten vidarebefordras till klienten")
   void skapaInkomst_returns404_whenIndividNotFound()
   {
      IndividWireMockTestResource.getServer().stubFor(post(urlEqualTo("/individ/sok"))
            .willReturn(aResponse().withStatus(404)));

      given()
            .contentType(ContentType.JSON)
            .body(SKAPA_INKOMST_REQUEST)
            .when()
            .post("/individ/inkomster")
            .then()
            .statusCode(404);
   }

   @Test
   @DisplayName("IUBFF-FR-06.1: saknat obligatoriskt fält orsak returnerar 400")
   void skapaInkomst_returns400_whenRequiredFieldsMissing()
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
                      "belopp": 10000.0,
                      "datum": "2024-06-01",
                      "from": "2024-06-01"
                    }
                  }
                  """.formatted(UPPGIFTSLAMNADE_TYP_ID, KANALTYP_ID))
            .when()
            .post("/individ/inkomster")
            .then()
            .statusCode(400);
   }

   @Test
   @DisplayName("IUBFF-FR-06.6: otillgänglig informationsutbyte-tjänst returnerar 502")
   void skapaInkomst_returns502_whenInformationsutbyteUnreachable()
   {
      stubSokIndivid200();
      var server = InformationsutbyteWireMockTestResource.getServer();
      server.stop();
      try
      {
         given()
               .contentType(ContentType.JSON)
               .body(SKAPA_INKOMST_REQUEST)
               .when()
               .post("/individ/inkomster")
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
