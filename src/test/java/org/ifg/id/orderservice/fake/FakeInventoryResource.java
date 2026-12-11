package org.ifg.id.orderservice.fake;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.ifg.id.orderservice.dto.ProductDto;


@Path("/api/inventory")
@Produces(MediaType.APPLICATION_JSON)
public class FakeInventoryResource {

    private final FakeInventoryState state;

    public FakeInventoryResource(FakeInventoryState state) {
        this.state = state;
    }

    @GET
    @Path("/{id}")
    public Response getInventory(@PathParam("id") String id) throws InterruptedException {
        FakeInventoryState.Behaviour behaviour = state.nextCall(id);
        return switch (behaviour) {
            case OK -> Response.ok(product(id)).build();
            case SLOW -> {
                Thread.sleep(FakeInventoryState.SLOW_DELAY_MS);
                yield Response.ok(product(id)).build();
            }
            case SERVER_ERROR -> Response.serverError().build();
            case SERVICE_UNAVAILABLE -> Response.status(Response.Status.SERVICE_UNAVAILABLE).build();
            case BAD_REQUEST -> Response.status(Response.Status.BAD_REQUEST).build();
            case NOT_FOUND -> Response.status(Response.Status.NOT_FOUND).build();
        };
    }

    static ProductDto product(String id) {
        return new ProductDto(id, "Laptop " + id, 10, true);
    }
}
