package se.fk.github.informationsutbytebff;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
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
 * Component tests for referensdata endpoints (IUBFF-FR-10, IUBFF-NFR-02).
 */
@QuarkusTest
@QuarkusTestResource(ReferensdataWireMockTestResource.class)
class ReferensdataControllerTest
{

   static final String REFERENSDATA_ID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";

   static final String REFERENSDATA_LIST_RESPONSE = """
         [
           {
             "id": "%s",
             "kod": "TEST-KOD",
             "namn": "Testnamn"
           }
         ]
         """.formatted(REFERENSDATA_ID);

   @BeforeEach
   void setUp()
   {
      ReferensdataWireMockTestResource.getServer().resetAll();
   }

   @Test
   @DisplayName("IUBFF-FR-10.2: GET /referensdata/idtyp returnerar 200 med lista av referensdata")
   void getIdtyper_returns200()
   {
      stubGet("/idtyp");

      given()
            .when()
            .get("/referensdata/idtyp")
            .then()
            .statusCode(200)
            .body("$", hasSize(1))
            .body("[0].id", equalTo(REFERENSDATA_ID))
            .body("[0].kod", equalTo("TEST-KOD"))
            .body("[0].namn", equalTo("Testnamn"));
   }

   @Test
   @DisplayName("IUBFF-FR-10.2: GET /referensdata/yrkandestatus returnerar 200 med lista av referensdata")
   void getYrkandestatusar_returns200()
   {
      stubGet("/yrkandestatus");

      given()
            .when()
            .get("/referensdata/yrkandestatus")
            .then()
            .statusCode(200)
            .body("$", hasSize(1));
   }

   @Test
   @DisplayName("IUBFF-FR-10.2: GET /referensdata/avsiktstyp returnerar 200 med lista av referensdata")
   void getAvsiktstyper_returns200()
   {
      stubGet("/avsiktstyp");

      given()
            .when()
            .get("/referensdata/avsiktstyp")
            .then()
            .statusCode(200)
            .body("$", hasSize(1));
   }

   @Test
   @DisplayName("IUBFF-FR-10.2: GET /referensdata/kanaltyp returnerar 200 med lista av referensdata")
   void getKanaltyper_returns200()
   {
      stubGet("/kanaltyp");

      given()
            .when()
            .get("/referensdata/kanaltyp")
            .then()
            .statusCode(200)
            .body("$", hasSize(1));
   }

   @Test
   @DisplayName("IUBFF-FR-10.2: GET /referensdata/uppgiftlamnandetyp returnerar 200 med lista av referensdata")
   void getUppgiftlamnandetyper_returns200()
   {
      stubGet("/uppgiftlamnandetyp");

      given()
            .when()
            .get("/referensdata/uppgiftlamnandetyp")
            .then()
            .statusCode(200)
            .body("$", hasSize(1));
   }

   @Test
   @DisplayName("IUBFF-FR-10.3: otillgänglig referensdata-adapter returnerar 502")
   void getReferensdata_returns502_whenAdapterUnreachable()
   {
      var server = ReferensdataWireMockTestResource.getServer();
      server.stop();
      try
      {
         given()
               .when()
               .get("/referensdata/idtyp")
               .then()
               .statusCode(502);
      }
      finally
      {
         server.start();
      }
   }

   private static void stubGet(String path)
   {
      ReferensdataWireMockTestResource.getServer().stubFor(
            get(urlEqualTo(path))
                  .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(REFERENSDATA_LIST_RESPONSE)));
   }
}
