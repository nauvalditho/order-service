package org.ifg.id.orderservice;

import org.ifg.id.orderservice.dto.ProductDto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductDtoTest {

    @Test
    void canFulfil() {
        ProductDto product = new ProductDto("P-1", "Laptop", 5, true);

        assertTrue(product.canFulfil(5));
        assertFalse(product.canFulfil(6));
        assertFalse(product.canFulfil(0));
        assertFalse(new ProductDto("P-1", "Laptop", 5, false).canFulfil(1));
    }

    @Test
    void fallbackValueIsSafe() {
        ProductDto fallback = ProductDto.unavailable("P-1");

        assertEquals("P-1", fallback.id());
        assertEquals(0, fallback.stock());
        assertFalse(fallback.available());
        assertFalse(fallback.canFulfil(1));
    }
}
