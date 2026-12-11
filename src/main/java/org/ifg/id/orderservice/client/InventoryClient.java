package org.ifg.id.orderservice.client;

import io.quarkus.rest.client.reactive.ClientExceptionMapper;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import org.ifg.id.orderservice.dto.ProductDto;
import org.ifg.id.orderservice.exception.InventoryClientException;
import org.ifg.id.orderservice.exception.InventoryUnavailableException;


@Path("/api/inventory")
@RegisterRestClient(configKey = "inventory-api")
@Produces(MediaType.APPLICATION_JSON)
public interface InventoryClient {

    @GET
    @Path("/{id}")
    ProductDto getInventory(@PathParam("id") String id);


    @ClientExceptionMapper
    static RuntimeException toException(Response response) {
        int status = response.getStatus();
        if (status >= 400 && status < 500) {
            return new InventoryClientException(status, "InventoryService rejected the request with HTTP " + status);
        }
        if (status >= 500) {
            return new InventoryUnavailableException(status, "InventoryService failed with HTTP " + status);
        }
        return null;
    }
}
