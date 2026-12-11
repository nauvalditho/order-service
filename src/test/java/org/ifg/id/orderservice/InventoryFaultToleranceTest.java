package org.ifg.id.orderservice;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.ifg.id.orderservice.dto.ProductDto;
import org.ifg.id.orderservice.exception.InventoryClientException;
import org.ifg.id.orderservice.fake.FakeInventoryState;
import org.ifg.id.orderservice.fake.FakeInventoryState.Behaviour;
import org.ifg.id.orderservice.service.InventoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


@QuarkusTest
class InventoryFaultToleranceTest {

    @Inject
    FakeInventoryState inventory;

    @Inject
    InventoryService inventoryService;

    @Test
    @DisplayName("Happy path: real stock is returned after one call")
    void happyPath() {
        inventory.always("P-HAPPY", Behaviour.OK);

        given().queryParam("quantity", 2)
                .when().get("/api/orders/check/P-HAPPY")
                .then().statusCode(200)
                .body("orderable", is(true))
                .body("inventoryDegraded", is(false))
                .body("product.id", equalTo("P-HAPPY"))
                .body("product.stock", is(10))
                .body("product.available", is(true));

        assertEquals(1, inventory.calls("P-HAPPY"));
    }

    @Test
    @DisplayName("Happy path: not enough stock means not orderable, without fallback")
    void happyPathInsufficientStock() {
        inventory.always("P-LOW", Behaviour.OK);

        given().queryParam("quantity", 50)
                .when().get("/api/orders/check/P-LOW")
                .then().statusCode(200)
                .body("orderable", is(false))
                .body("inventoryDegraded", is(false));
    }

    @Test
    @DisplayName("Retry: a 500 on the first call, then success on the second")
    void retrySucceedsAfterServerError() {
        inventory.script("P-RETRY-500", List.of(Behaviour.SERVER_ERROR), Behaviour.OK);

        ProductDto product = inventoryService.getInventory("P-RETRY-500");

        assertEquals(10, product.stock());
        assertTrue(product.available());
        assertEquals(2, inventory.calls("P-RETRY-500"));
    }

    @Test
    @DisplayName("Retry: two 503s, then success on the third and last attempt")
    void retrySucceedsOnLastAttempt() {
        inventory.script("P-RETRY-503",
                List.of(Behaviour.SERVICE_UNAVAILABLE, Behaviour.SERVICE_UNAVAILABLE), Behaviour.OK);

        given().when().get("/api/orders/check/P-RETRY-503")
                .then().statusCode(200)
                .body("orderable", is(true))
                .body("inventoryDegraded", is(false));

        assertEquals(3, inventory.calls("P-RETRY-503"));
    }

    @Test
    @DisplayName("Retry: a timed-out first call is retried and the second call succeeds")
    void retrySucceedsAfterTimeout() {
        inventory.script("P-RETRY-SLOW", List.of(Behaviour.SLOW), Behaviour.OK);

        ProductDto product = inventoryService.getInventory("P-RETRY-SLOW");

        assertEquals(10, product.stock());
        assertEquals(2, inventory.calls("P-RETRY-SLOW"));
    }

    @Test
    @DisplayName("Fallback: InventoryService keeps failing, so 3 attempts then the safe fallback")
    void fallbackAfterPersistentFailure() {
        inventory.always("P-DOWN", Behaviour.SERVER_ERROR);

        given().when().get("/api/orders/check/P-DOWN")
                .then().statusCode(200)
                .body("orderable", is(false))
                .body("inventoryDegraded", is(true))
                .body("product.id", equalTo("P-DOWN"))
                .body("product.name", equalTo(ProductDto.UNAVAILABLE_NAME))
                .body("product.stock", is(0))
                .body("product.available", is(false));

        assertEquals(3, inventory.calls("P-DOWN"), "1 call + maxRetries 2");
    }

    @Test
    @DisplayName("Fallback: InventoryService is too slow, so the call is cut off and the fallback answers in time")
    void fallbackOnHighLatency() {
        inventory.always("P-SLOW", Behaviour.SLOW);

        long start = System.nanoTime();
        ProductDto product = inventoryService.getInventory("P-SLOW");
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        assertEquals(ProductDto.unavailable("P-SLOW"), product);
        assertTrue(inventory.calls("P-SLOW") >= 2, "a timeout is retried");
        // 3 x 1000 ms timeout + 2 x (200 ms delay + up to 100 ms jitter), plus some slack.
        assertTrue(elapsedMs < 5000, "caller waited " + elapsedMs + " ms, which is more than the upper bound");
        // Without the timeout the caller would wait at least 3 x 1500 ms for the slow server.
        assertTrue(elapsedMs < 3 * FakeInventoryState.SLOW_DELAY_MS,
                "the timeout must cut slow calls short; waited " + elapsedMs + " ms");
    }

    @Test
    @DisplayName("No retry on 400 Bad Request, and the 400 reaches the caller instead of the fallback")
    void badRequestIsNotRetried() {
        inventory.always("P-BAD", Behaviour.BAD_REQUEST);

        given().when().get("/api/orders/check/P-BAD")
                .then().statusCode(400);

        assertEquals(1, inventory.calls("P-BAD"));
    }

    @Test
    @DisplayName("No retry on 404 Not Found either: the service throws InventoryClientException")
    void notFoundIsNotRetried() {
        inventory.always("P-MISSING", Behaviour.NOT_FOUND);

        InventoryClientException error = assertThrows(InventoryClientException.class,
                () -> inventoryService.getInventory("P-MISSING"));

        assertEquals(404, error.getStatus());
        assertEquals(1, inventory.calls("P-MISSING"));
    }

    @Test
    @DisplayName("Invalid quantity is rejected before InventoryService is called")
    void invalidQuantity() {
        inventory.always("P-QTY", Behaviour.OK);

        given().queryParam("quantity", 0)
                .when().get("/api/orders/check/P-QTY")
                .then().statusCode(400);

        assertEquals(0, inventory.calls("P-QTY"));
    }
}
