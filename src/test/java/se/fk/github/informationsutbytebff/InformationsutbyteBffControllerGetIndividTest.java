package se.fk.github.informationsutbytebff;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

/**
 * Component tests for {@code GET /individ/{individId}} (IUBFF-FR-01.3, IUBFF-NFR-02).
 */
@QuarkusTest
@QuarkusTestResource(IndividWireMockTestResource.class)
@QuarkusTestResource(InformationsutbyteWireMockTestResource.class)
class InformationsutbyteBffControllerGetIndividTest
{

   static final String INDIVID_UUID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
   static final String INKOMST_UUID = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
   static final String PERIODISERING_UUID = "cccccccc-cccc-cccc-cccc-cccccccccccc";
   static final String INKOMST_TYP = "TJANST";

   static final String GET_INDIVID_RESPONSE = """
         {
           "id": "%s",
           "fysiskPerson": {
             "pnr": "19900101-1234",
             "fornamn": "Anna",
             "efternamn": "Svensson",
             "kon": "KVINNA",
             "inkomster": [
               {
                 "typ": "%s",
                 "id": "%s",
                 "version": 1,
                 "belopp": 25000.0,
                 "datum": "2024-01-01",
                 "from": "2024-01-01",
                 "periodiseringar": [
                   {
                     "id": "%s",
                     "version": 1,
                     "from": "2024-01-01",
                     "tom": "2024-01-31",
                     "summaForPeriod": 25000.0
                   }
                 ]
               }
             ]
           }
         }
         """.formatted(INDIVID_UUID, INKOMST_TYP, INKOMST_UUID, PERIODISERING_UUID);

   @BeforeEach
   void setUp()
   {
      IndividWireMockTestResource.getServer().resetAll();
      InformationsutbyteWireMockTestResource.getServer().resetAll();
   }

   @Test
   @DisplayName("IUBFF-FR-02.1: framgångsrik hämtning returnerar individens inkomster")
   void getIndivid_returnsIndividData()
   {
      stubGetIndivid200();

      given()
            .contentType(ContentType.JSON)
            .when()
            .get("/individ/" + INDIVID_UUID)
            .then()
            .statusCode(200)
            .body("inkomster", hasSize(1))
            .body("inkomster[0].id", equalTo(INKOMST_UUID))
            .body("inkomster[0].typ", equalTo(INKOMST_TYP));
   }

   @Test
   @DisplayName("IUBFF-FR-07.3: 404 från informationsutbyte-tjänsten vidarebefordras till klienten")
   void getIndivid_returns404_whenIndividNotFound()
   {
      InformationsutbyteWireMockTestResource.getServer().stubFor(
            get(urlEqualTo("/individ/" + INDIVID_UUID))
                  .willReturn(aResponse().withStatus(404)));

      given()
            .contentType(ContentType.JSON)
            .when()
            .get("/individ/" + INDIVID_UUID)
            .then()
            .statusCode(404);
   }

   @Test
   @DisplayName("IUBFF-FR-07.5: otillgänglig informationsutbyte-tjänst returnerar 502")
   void getIndivid_returns502_whenInformationsutbyteUnreachable()
   {
      var server = InformationsutbyteWireMockTestResource.getServer();
      server.stop();
      try
      {
         given()
               .contentType(ContentType.JSON)
               .when()
               .get("/individ/" + INDIVID_UUID)
               .then()
               .statusCode(502);
      }
      finally
      {
         server.start();
      }
   }

   private static void stubGetIndivid200()
   {
      InformationsutbyteWireMockTestResource.getServer().stubFor(
            get(urlEqualTo("/individ/" + INDIVID_UUID))
                  .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(GET_INDIVID_RESPONSE)));
   }
}
