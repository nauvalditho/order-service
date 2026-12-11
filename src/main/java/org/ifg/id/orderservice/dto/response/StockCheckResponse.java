package org.ifg.id.orderservice.dto.response;


import org.ifg.id.orderservice.dto.ProductDto;

public record StockCheckResponse(String productId, int requestedQuantity, boolean orderable, boolean inventoryDegraded, ProductDto product) {

}
