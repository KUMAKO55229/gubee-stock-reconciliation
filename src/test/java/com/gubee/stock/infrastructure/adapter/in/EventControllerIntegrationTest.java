package com.gubee.stock.infrastructure.adapter.in;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class EventControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("stockdb")
            .withUsername("stockuser")
            .withPassword("stockpass");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String API_KEY = "test-key";

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE stock_history, stock_event, order_tracking, stock_balance RESTART IDENTITY CASCADE");
    }

    @Test
    void stockAdjusted_setsAbsoluteBalance() throws Exception {
        postEvent(buildAdjustEvent("adj-001", "account-test", "SKU-1", 10, null));

        mockMvc.perform(get("/stocks/account-test/SKU-1").header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(10));
    }

    @Test
    void orderCreated_decrementsStock() throws Exception {
        postEvent(buildAdjustEvent("adj-002", "account-test", "SKU-2", 10, null));
        postEvent(buildOrderCreatedEvent("ord-002", "account-test", "SKU-2", "ML-001", 2));

        mockMvc.perform(get("/stocks/account-test/SKU-2").header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(8));
    }

    @Test
    void orderCancelled_restoresStock() throws Exception {
        postEvent(buildAdjustEvent("adj-003", "account-test", "SKU-3", 10, null));
        postEvent(buildOrderCreatedEvent("ord-003", "account-test", "SKU-3", "ML-003", 3));
        postEvent(buildOrderCancelledEvent("can-003", "account-test", "SKU-3", "ML-003", 3));

        mockMvc.perform(get("/stocks/account-test/SKU-3").header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(10));
    }

    @Test
    void duplicateEventId_isIgnored() throws Exception {
        postEvent(buildAdjustEvent("adj-004", "account-test", "SKU-4", 10, null));
        postEvent(buildOrderCreatedEvent("ord-004", "account-test", "SKU-4", "ML-004", 2));

        mockMvc.perform(post("/events")
                        .header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildOrderCreatedEvent("ord-004", "account-test", "SKU-4", "ML-004", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IGNORED"))
                .andExpect(jsonPath("$.statusReason").value(containsString("Duplicate eventId")));

        mockMvc.perform(get("/stocks/account-test/SKU-4").header("X-API-Key", API_KEY))
                .andExpect(jsonPath("$.availableQuantity").value(8));
    }

    @Test
    void duplicateCancellation_isIgnored() throws Exception {
        postEvent(buildAdjustEvent("adj-005", "account-test", "SKU-5", 10, null));
        postEvent(buildOrderCreatedEvent("ord-005", "account-test", "SKU-5", "SHP-005", 2));
        postEvent(buildOrderCancelledEvent("can-005a", "account-test", "SKU-5", "SHP-005", 2));

        mockMvc.perform(post("/events")
                        .header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildOrderCancelledEvent("can-005b", "account-test", "SKU-5", "SHP-005", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IGNORED"));

        mockMvc.perform(get("/stocks/account-test/SKU-5").header("X-API-Key", API_KEY))
                .andExpect(jsonPath("$.availableQuantity").value(10));
    }

    @Test
    void cancellationBeforeOrder_returnsPending() throws Exception {
        postEvent(buildAdjustEvent("adj-006", "account-test", "SKU-6", 10, null));

        mockMvc.perform(post("/events")
                        .header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildOrderCancelledEvent("can-006", "account-test", "SKU-6", "SHP-999", 5))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(get("/stocks/account-test/SKU-6").header("X-API-Key", API_KEY))
                .andExpect(jsonPath("$.availableQuantity").value(10));
    }

    @Test
    void cancellationBeforeOrder_createArrives_closesPendingAndKeepsBalance() throws Exception {
        postEvent(buildAdjustEvent("adj-006b", "account-test", "SKU-6b", 10, null));
        postEvent(buildOrderCancelledEvent("can-006b", "account-test", "SKU-6b", "SHP-888", 5));

        postEvent(buildOrderCreatedEvent("ord-006b", "account-test", "SKU-6b", "SHP-888", 5));

        mockMvc.perform(get("/stocks/account-test/SKU-6b").header("X-API-Key", API_KEY))
                .andExpect(jsonPath("$.availableQuantity").value(10));

        mockMvc.perform(get("/events").param("status", "PENDING").header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void stockHistory_recordsChanges() throws Exception {
        postEvent(buildAdjustEvent("adj-hist", "account-test", "SKU-H", 10, null));
        postEvent(buildOrderCreatedEvent("ord-hist", "account-test", "SKU-H", "ML-HIST", 3));

        mockMvc.perform(get("/stocks/account-test/SKU-H/history").header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].eventType").value("ORDER_CREATED"))
                .andExpect(jsonPath("$[1].quantityBefore").value(10))
                .andExpect(jsonPath("$[1].quantityAfter").value(7));
    }

    @Test
    void insufficientStock_returnsInconsistentWithFloorZero() throws Exception {
        postEvent(buildAdjustEvent("adj-007", "account-test", "SKU-7", 2, null));

        mockMvc.perform(post("/events")
                        .header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildOrderCreatedEvent("ord-007", "account-test", "SKU-7", "AMZ-007", 10))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value("INCONSISTENT"));

        mockMvc.perform(get("/stocks/account-test/SKU-7").header("X-API-Key", API_KEY))
                .andExpect(jsonPath("$.availableQuantity").value(0));
    }

    @Test
    void marketplaceRestored_thenOrderCancelled_doesNotDoubleRestore() throws Exception {
        postEvent(buildAdjustEvent("adj-008", "account-test", "SKU-8", 20, null));
        postEvent(buildOrderCreatedEvent("ord-008", "account-test", "SKU-8", "SHP-008", 4));
        postEvent(buildMarketplaceRestoredEvent("rest-008", "account-test", "SKU-8", "SHP-008", 4));

        mockMvc.perform(get("/stocks/account-test/SKU-8").header("X-API-Key", API_KEY))
                .andExpect(jsonPath("$.availableQuantity").value(20));

        mockMvc.perform(post("/events")
                        .header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                buildOrderCancelledEvent("can-008", "account-test", "SKU-8", "SHP-008", 4))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IGNORED"));

        mockMvc.perform(get("/stocks/account-test/SKU-8").header("X-API-Key", API_KEY))
                .andExpect(jsonPath("$.availableQuantity").value(20));
    }

    @Test
    void concurrentOrders_sameSku_neverGoesNegative() throws Exception {
        postEvent(buildAdjustEvent("adj-conc", "account-conc", "SKU-CONC", 5, null));

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        List<Exception> failures = new ArrayList<>();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        executor.submit(runConcurrentOrder("ord-conc-1", "ML-CONC-1", ready, start, done, failures));
        executor.submit(runConcurrentOrder("ord-conc-2", "ML-CONC-2", ready, start, done, failures));

        assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
        start.countDown();
        assertThat(done.await(20, TimeUnit.SECONDS)).isTrue();
        executor.shutdown();

        assertThat(failures).isEmpty();

        Integer balance = jdbcTemplate.queryForObject(
                "SELECT available_quantity FROM stock_balance WHERE account_id = ? AND sku = ?",
                Integer.class, "account-conc", "SKU-CONC");
        assertThat(balance).isNotNull();
        assertThat(balance).isBetween(0, 5);

        Long orders = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM stock_event WHERE account_id = ? AND sku = ? AND type = 'ORDER_CREATED'",
                Long.class, "account-conc", "SKU-CONC");
        assertThat(orders).isEqualTo(2);
    }

    @Test
    void stockSyncSent_doesNotChangeBalance() throws Exception {
        postEvent(buildAdjustEvent("adj-sync", "account-test", "SKU-SYNC", 10, null));
        postEvent(buildStockSyncEvent("sync-001", "account-test", "SKU-SYNC", 8));

        mockMvc.perform(get("/stocks/account-test/SKU-SYNC").header("X-API-Key", API_KEY))
                .andExpect(jsonPath("$.availableQuantity").value(10));
    }

    @Test
    void listInconsistencies_exposesInconsistentEvents() throws Exception {
        postEvent(buildAdjustEvent("adj-inc", "account-test", "SKU-INC", 2, null));
        postEvent(buildOrderCreatedEvent("ord-inc", "account-test", "SKU-INC", "ML-INC", 10));

        mockMvc.perform(get("/events/inconsistencies").header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("INCONSISTENT"));

        mockMvc.perform(get("/inconsistencies").header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].eventId").value("ord-inc"));
    }

    @Test
    void multiAccount_balancesAreIsolated() throws Exception {
        postEvent(buildAdjustEvent("adj-a1", "account-a1", "SKU-M", 10, null));
        postEvent(buildAdjustEvent("adj-a2", "account-a2", "SKU-M", 20, null));
        postEvent(buildOrderCreatedEvent("ord-a1", "account-a1", "SKU-M", "ML-A1", 3));

        mockMvc.perform(get("/stocks/account-a1/SKU-M").header("X-API-Key", API_KEY))
                .andExpect(jsonPath("$.availableQuantity").value(7));
        mockMvc.perform(get("/stocks/account-a2/SKU-M").header("X-API-Key", API_KEY))
                .andExpect(jsonPath("$.availableQuantity").value(20));
    }

    @Test
    void missingApiKey_returns401() throws Exception {
        mockMvc.perform(get("/stocks/account-test/SKU-1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidApiKey_returns403() throws Exception {
        mockMvc.perform(get("/stocks/account-test/SKU-1").header("X-API-Key", "wrong-key"))
                .andExpect(status().isForbidden());
    }

    @Test
    void healthEndpoint_isPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    private void postEvent(Object event) throws Exception {
        mockMvc.perform(post("/events")
                .header("X-API-Key", API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(event)));
    }

    private Runnable runConcurrentOrder(String eventId, String orderId,
                                         CountDownLatch ready, CountDownLatch start,
                                         CountDownLatch done, List<Exception> failures) {
        return () -> {
            try {
                ready.countDown();
                start.await(10, TimeUnit.SECONDS);
                mockMvc.perform(post("/events")
                                .header("X-API-Key", API_KEY)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                        buildOrderCreatedEvent(eventId, "account-conc", "SKU-CONC", orderId, 4))))
                        .andExpect(status().is2xxSuccessful());
            } catch (Exception e) {
                failures.add(e);
            } finally {
                done.countDown();
            }
        };
    }

    private Map<String, Object> buildAdjustEvent(String eventId, String accountId, String sku,
                                                  int available, String reason) {
        var map = new java.util.HashMap<String, Object>();
        map.put("eventId", eventId);
        map.put("type", "STOCK_ADJUSTED");
        map.put("occurredAt", Instant.now().toString());
        map.put("accountId", accountId);
        map.put("sku", sku);
        map.put("available", available);
        if (reason != null) map.put("reason", reason);
        return map;
    }

    private Map<String, Object> buildOrderCreatedEvent(String eventId, String accountId, String sku,
                                                        String orderId, int quantity) {
        return Map.of(
                "eventId", eventId,
                "type", "ORDER_CREATED",
                "occurredAt", Instant.now().toString(),
                "accountId", accountId,
                "sku", sku,
                "marketplace", "MERCADO_LIVRE",
                "externalOrderId", orderId,
                "quantity", quantity);
    }

    private Map<String, Object> buildOrderCancelledEvent(String eventId, String accountId, String sku,
                                                          String orderId, int quantity) {
        return Map.of(
                "eventId", eventId,
                "type", "ORDER_CANCELLED",
                "occurredAt", Instant.now().toString(),
                "accountId", accountId,
                "sku", sku,
                "marketplace", "MERCADO_LIVRE",
                "externalOrderId", orderId,
                "quantity", quantity);
    }

    private Map<String, Object> buildMarketplaceRestoredEvent(String eventId, String accountId, String sku,
                                                               String orderId, int quantity) {
        return Map.of(
                "eventId", eventId,
                "type", "MARKETPLACE_STOCK_RESTORED",
                "occurredAt", Instant.now().toString(),
                "accountId", accountId,
                "sku", sku,
                "marketplace", "SHOPEE",
                "externalOrderId", orderId,
                "quantity", quantity);
    }

    private Map<String, Object> buildStockSyncEvent(String eventId, String accountId, String sku, int quantitySent) {
        return Map.of(
                "eventId", eventId,
                "type", "STOCK_SYNC_SENT",
                "occurredAt", Instant.now().toString(),
                "accountId", accountId,
                "sku", sku,
                "marketplace", "MERCADO_LIVRE",
                "quantitySent", quantitySent);
    }
}
