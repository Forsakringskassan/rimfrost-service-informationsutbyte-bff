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

/**
 * Component tests for {@code POST /individ/sok} (IUBFF-FR-01, IUBFF-NFR-02).
 */
@QuarkusTest
@QuarkusTestResource(IndividWireMockTestResource.class)
@QuarkusTestResource(InformationsutbyteWireMockTestResource.class)
class InformationsutbyteBffControllerSokIndividTest
{

   static final String INDIVID_UUID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";

   static final String SOK_INDIVID_RESPONSE = """
         {"id": "%s"}
         """.formatted(INDIVID_UUID);

   static final String IDTYP_UUID = "11111111-1111-1111-1111-111111111111";

   static final String SOK_INDIVID_REQUEST = """
         {
           "typId": "%s",
           "varde": "19900101-1234"
         }
         """.formatted(IDTYP_UUID);

   @BeforeEach
   void setUp()
   {
      IndividWireMockTestResource.getServer().resetAll();
      InformationsutbyteWireMockTestResource.getServer().resetAll();
   }

   @Test
   @DisplayName("IUBFF-FR-01.1: framgångsrik sökning returnerar individens id")
   void sokIndivid_returnsIndividId()
   {
      stubSokIndivid200();

      given()
            .contentType(ContentType.JSON)
            .body(SOK_INDIVID_REQUEST)
            .when()
            .post("/individ/sok")
            .then()
            .statusCode(200)
            .body("id", equalTo(INDIVID_UUID));
   }

   @Test
   @DisplayName("IUBFF-FR-07.2: 404 från individ-tjänsten vidarebefordras till klienten")
   void sokIndivid_returns404_whenIndividNotFound()
   {
      IndividWireMockTestResource.getServer().stubFor(post(urlEqualTo("/individ/sok"))
            .willReturn(aResponse().withStatus(404)));

      given()
            .contentType(ContentType.JSON)
            .body(SOK_INDIVID_REQUEST)
            .when()
            .post("/individ/sok")
            .then()
            .statusCode(404);
   }

   @Test
   @DisplayName("IUBFF-FR-07.1: saknade obligatoriska fält i Idtyp returnerar 400")
   void sokIndivid_returns400_whenIdtypFieldsMissing()
   {
      given()
            .contentType(ContentType.JSON)
            .body("{}")
            .when()
            .post("/individ/sok")
            .then()
            .statusCode(400);
   }

   @Test
   @DisplayName("IUBFF-FR-07.5: otillgänglig individ-tjänst returnerar 502")
   void sokIndivid_returns502_whenIndividUnreachable()
   {
      var server = IndividWireMockTestResource.getServer();
      server.stop();
      try
      {
         given()
               .contentType(ContentType.JSON)
               .body(SOK_INDIVID_REQUEST)
               .when()
               .post("/individ/sok")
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
