package com.yubi.bondpricing.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BondPricingApiIT {

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        String url = System.getenv().getOrDefault(
                "SPRING_DATASOURCE_URL", "jdbc:postgresql://localhost:55432/yubi_bond_pricing");
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> "yubi");
        registry.add("spring.datasource.password", () -> "yubi_secret");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthAndSeededMarketCurveAreAvailable() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/v1/market-data/curves/SYNTH-INR-2025-06-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.snapshotId").value("SYNTH-INR-2025-06-01"))
                .andExpect(jsonPath("$.synthetic").value(true))
                .andExpect(jsonPath("$.nodes", hasSize(6)));
    }

    @Test
    void createsBondPricesAndPersistsAuditResultInPostgres() throws Exception {
        String bondId = "IT-BOND-" + System.nanoTime();
        String createBondPayload = """
                {
                  "bondId": "%s",
                  "issuer": "Yubi Integration Corp",
                  "currency": "INR",
                  "faceValue": 1000.00,
                  "couponRate": 0.08,
                  "issueDate": "2025-06-01",
                  "maturityDate": "2027-06-01",
                  "couponFrequency": "SEMI_ANNUAL",
                  "redemptionValue": 1000.00,
                  "dayCountConvention": "ACT_365F",
                  "businessDayConvention": "MODIFIED_FOLLOWING",
                  "holidayCalendarName": "WEEKEND_ONLY",
                  "endOfMonth": false,
                  "stubType": "NONE"
                }
                """.formatted(bondId);

        mockMvc.perform(post("/api/v1/bonds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBondPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bondId").value(bondId));

        mockMvc.perform(get("/api/v1/bonds/" + bondId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issuer").value("Yubi Integration Corp"));

        String pricePayload = """
                {
                  "bondId": "%s",
                  "settlementDate": "2025-06-15",
                  "snapshotId": "SYNTH-INR-2025-06-01"
                }
                """.formatted(bondId);

        MvcResult priceResult = mockMvc.perform(post("/api/v1/pricing/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pricePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bondId").value(bondId))
                .andExpect(jsonPath("$.snapshotId").value("SYNTH-INR-2025-06-01"))
                .andExpect(jsonPath("$.valuedCashFlows", hasSize(5)))
                .andReturn();

        JsonNode json = objectMapper.readTree(priceResult.getResponse().getContentAsString());
        String pricingId = json.get("pricingId").asText();

        mockMvc.perform(get("/api/v1/pricing/" + pricingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pricingId").value(pricingId))
                .andExpect(jsonPath("$.dirtyPricePer100").value(json.get("dirtyPricePer100").asDouble()))
                .andExpect(jsonPath("$.valuedCashFlows", hasSize(5)));
    }

    @Test
    void supportsBatchPricingElasticityAndConsistentValidationErrors() throws Exception {
        String batchPayload = """
                {
                  "requests": [
                    {
                      "bondId": "YUBI-DEMO-INR-2028",
                      "settlementDate": "2025-06-15",
                      "snapshotId": "SYNTH-INR-2025-06-01"
                    },
                    {
                      "bondId": "YUBI-DEMO-INR-2028",
                      "settlementDate": "2025-06-20",
                      "snapshotId": "SYNTH-INR-2025-06-01"
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/pricing/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2))
                .andExpect(jsonPath("$.results", hasSize(2)));

        String elasticityPayload = """
                {
                  "initialPrice": 100.00,
                  "finalPrice": 90.00,
                  "initialQuantity": 100,
                  "finalQuantity": 130,
                  "simulated": true
                }
                """;

        mockMvc.perform(post("/api/v1/analytics/elasticity")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(elasticityPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classification").value("ELASTIC"));

        String invalidBondPayload = """
                {
                  "bondId": "",
                  "issuer": "Yubi",
                  "currency": "INR",
                  "faceValue": -10,
                  "couponRate": 0.05,
                  "issueDate": "2025-06-01",
                  "maturityDate": "2027-06-01",
                  "couponFrequency": "ANNUAL",
                  "dayCountConvention": "ACT_365F",
                  "businessDayConvention": "FOLLOWING",
                  "endOfMonth": false,
                  "stubType": "NONE"
                }
                """;

        mockMvc.perform(post("/api/v1/bonds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBondPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors.bondId").exists());
    }

    @Test
    void concurrentRequestsWithSameNewInlineBondIdSucceedWithoutRaceError() throws Exception {
        String sharedNewBondId = "IT-RACE-BOND-" + System.nanoTime();
        String inlinePricePayload = """
                {
                  "bond": {
                    "bondId": "%s",
                    "issuer": "Yubi Concurrent Race Test",
                    "currency": "INR",
                    "faceValue": 1000.00,
                    "couponRate": 0.075,
                    "issueDate": "2025-01-15",
                    "maturityDate": "2028-01-15",
                    "couponFrequency": "SEMI_ANNUAL",
                    "redemptionValue": 1000.00,
                    "dayCountConvention": "ACT_365F",
                    "businessDayConvention": "MODIFIED_FOLLOWING",
                    "holidayCalendarName": "WEEKEND_ONLY",
                    "endOfMonth": false,
                    "stubType": "NONE"
                  },
                  "settlementDate": "2025-06-15",
                  "snapshotId": "SYNTH-INR-2025-06-01"
                }
                """.formatted(sharedNewBondId);

        int threads = 8;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Double> dirtyPrices = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            List<Callable<Double>> tasks = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                tasks.add(() -> {
                    ready.countDown();
                    start.await();
                    MvcResult res = mockMvc.perform(post("/api/v1/pricing/price")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(inlinePricePayload))
                            .andExpect(status().isOk())
                            .andExpect(jsonPath("$.bondId").value(sharedNewBondId))
                            .andReturn();
                    JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
                    return json.get("dirtyPricePer100").asDouble();
                });
            }

            List<Future<Double>> futures = tasks.stream().map(pool::submit).toList();
            ready.await();
            start.countDown();
            for (Future<Double> f : futures) {
                dirtyPrices.add(f.get());
            }
        }

        assertThat(dirtyPrices).hasSize(threads);
        assertThat(dirtyPrices).containsOnly(dirtyPrices.getFirst());
    }

    @Test
    void concurrentRequestsWithSameNewBondIdAndConflictingTermsReturn409Conflict() throws Exception {
        String sharedBondId = "IT-CONFLICT-BOND-" + System.nanoTime();
        String payloadTemplate = """
                {
                  "bond": {
                    "bondId": "%s",
                    "issuer": "Yubi Conflict Test",
                    "currency": "INR",
                    "faceValue": 1000.00,
                    "couponRate": %s,
                    "issueDate": "2025-01-15",
                    "maturityDate": "2028-01-15",
                    "couponFrequency": "SEMI_ANNUAL",
                    "redemptionValue": 1000.00,
                    "dayCountConvention": "ACT_365F",
                    "businessDayConvention": "MODIFIED_FOLLOWING",
                    "holidayCalendarName": "WEEKEND_ONLY",
                    "endOfMonth": false,
                    "stubType": "NONE"
                  },
                  "settlementDate": "2025-06-15",
                  "snapshotId": "SYNTH-INR-2025-06-01"
                }
                """;
        String payloadA = payloadTemplate.formatted(sharedBondId, "0.075");
        String payloadB = payloadTemplate.formatted(sharedBondId, "0.095");

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> statuses = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Callable<Integer> taskA = () -> {
                ready.countDown();
                start.await();
                return mockMvc.perform(post("/api/v1/pricing/price")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(payloadA))
                        .andReturn().getResponse().getStatus();
            };
            Callable<Integer> taskB = () -> {
                ready.countDown();
                start.await();
                return mockMvc.perform(post("/api/v1/pricing/price")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(payloadB))
                        .andReturn().getResponse().getStatus();
            };

            Future<Integer> fA = pool.submit(taskA);
            Future<Integer> fB = pool.submit(taskB);
            ready.await();
            start.countDown();
            statuses.add(fA.get());
            statuses.add(fB.get());
        }

        assertThat(statuses).containsExactlyInAnyOrder(200, 409);
    }
}
