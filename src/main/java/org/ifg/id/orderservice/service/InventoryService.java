package org.ifg.id.orderservice.service;

import org.ifg.id.orderservice.dto.ProductDto;

public interface InventoryService {

    ProductDto getInventory(String productId);
}
