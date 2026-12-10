package se.fk.github.informationsutbytebff;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

/**
 * Component tests for {@code POST /individ/sok} (IUBFF-FR-01, IUBFF-NFR-02).
 */
@QuarkusTest
@QuarkusTestResource(IndividWireMockTestResource.class)
@QuarkusTestResource(InformationsutbyteWireMockTestResource.class)
class InformationsutbyteBffControllerSokIndividTest
{

   static final String INDIVID_UUID = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
   static final String INKOMST_UUID = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
   static final String PERIODISERING_UUID = "cccccccc-cccc-cccc-cccc-cccccccccccc";

   static final String SOK_INDIVID_RESPONSE = """
         {"id": "%s"}
         """.formatted(INDIVID_UUID);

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
                 "typ": "TJANST",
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
         """.formatted(INDIVID_UUID, INKOMST_UUID, PERIODISERING_UUID);

   static final String SOK_INDIVID_REQUEST = """
         {
           "individ": {
             "typId": "PNR",
             "varde": "19900101-1234"
           }
         }
         """;

   @BeforeEach
   void setUp()
   {
      IndividWireMockTestResource.getServer().resetAll();
      InformationsutbyteWireMockTestResource.getServer().resetAll();
   }

   @Test
   @DisplayName("IUBFF-FR-01: framgångsrik sökning returnerar individens inkomster")
   void sokIndivid_returnsIndividMedInkomster()
   {
      stubSokIndivid200();
      stubGetIndivid200();

      given()
            .contentType(ContentType.JSON)
            .body(SOK_INDIVID_REQUEST)
            .when()
            .post("/individ/sok")
            .then()
            .statusCode(200)
            .body("individ.inkomster", hasSize(1))
            .body("individ.inkomster[0].id", equalTo(INKOMST_UUID))
            .body("individ.inkomster[0].typ", equalTo("TJANST"));
   }

   @Test
   @DisplayName("IUBFF-FR-06.2: 404 från individ-tjänsten vidarebefordras till klienten")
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
   @DisplayName("IUBFF-FR-06.1: saknat obligatoriskt fält individ returnerar 400")
   void sokIndivid_returns400_whenIndividMissing()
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
   @DisplayName("IUBFF-FR-06.6: otillgänglig individ-tjänst returnerar 502")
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

   @Test
   @DisplayName("IUBFF-FR-06.6: otillgänglig informationsutbyte-tjänst returnerar 502")
   void sokIndivid_returns502_whenInformationsutbyteUnreachable()
   {
      stubSokIndivid200();
      var server = InformationsutbyteWireMockTestResource.getServer();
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

   private static void stubGetIndivid200()
   {
      InformationsutbyteWireMockTestResource.getServer().stubFor(
            get(urlEqualTo("/individ/" + INDIVID_UUID))
                  .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(GET_INDIVID_RESPONSE)));
   }
}
