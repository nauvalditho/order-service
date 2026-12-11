package org.ifg.id.orderservice.resource;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.ifg.id.orderservice.dto.ProductDto;
import org.ifg.id.orderservice.dto.response.StockCheckResponse;
import org.ifg.id.orderservice.service.InventoryService;

@Path("/api/orders")
@Produces(MediaType.APPLICATION_JSON)
public class OrderResource {
    private final InventoryService inventoryService;

    public OrderResource(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GET
    @Path("/check/{productId}")
    public StockCheckResponse checkStock(@PathParam("productId") String productId,
                                         @QueryParam("quantity") @DefaultValue("1") int quantity) {
        if (quantity < 1) {
            throw new BadRequestException("quantity must be at least 1");
        }
        ProductDto product = inventoryService.getInventory(productId);
        boolean degraded = ProductDto.UNAVAILABLE_NAME.equals(product.name());
        return new StockCheckResponse(productId, quantity, product.canFulfil(quantity), degraded, product);
    }
}