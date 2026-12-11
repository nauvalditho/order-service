package org.ifg.id.orderservice.dto;


public record ProductDto(String id, String name, int stock, boolean available) {
    public static final String UNAVAILABLE_NAME = "INVENTORY_UNAVAILABLE";

    public static ProductDto unavailable(String id) {
        return new ProductDto(id, UNAVAILABLE_NAME, 0, false);
    }
    public boolean canFulfil(int quantity) {
        return available && quantity > 0 && stock >= quantity;
    }
}
