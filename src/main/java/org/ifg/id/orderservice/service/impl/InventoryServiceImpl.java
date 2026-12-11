package org.ifg.id.orderservice.service.impl;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.ProcessingException;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.eclipse.microprofile.faulttolerance.exceptions.TimeoutException;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.ifg.id.orderservice.client.InventoryClient;
import org.ifg.id.orderservice.dto.ProductDto;
import org.ifg.id.orderservice.exception.InventoryClientException;
import org.ifg.id.orderservice.exception.InventoryUnavailableException;
import org.ifg.id.orderservice.service.InventoryService;
import org.jboss.logging.Logger;

import java.time.temporal.ChronoUnit;


@ApplicationScoped
public class InventoryServiceImpl implements InventoryService {
    private static final Logger LOG = Logger.getLogger(InventoryServiceImpl.class);
    private final InventoryClient inventoryClient;
    public InventoryServiceImpl(@RestClient InventoryClient inventoryClient) {
        this.inventoryClient = inventoryClient;
    }

    @Override
    @Timeout(value = 1000, unit = ChronoUnit.MILLIS)
    @Retry(
            maxRetries = 2,
            delay = 200,
            delayUnit = ChronoUnit.MILLIS,
            jitter = 100,
            jitterDelayUnit = ChronoUnit.MILLIS,
            maxDuration = 3000,
            durationUnit = ChronoUnit.MILLIS,
            // Only errors that may go away on their own are retried.
            retryOn = {
                    InventoryUnavailableException.class,
                    ProcessingException.class,
                    TimeoutException.class
            },
            abortOn = InventoryClientException.class
    )
    @Fallback(fallbackMethod = "getInventoryFallback", skipOn = InventoryClientException.class)
    public ProductDto getInventory(String productId) {
        return inventoryClient.getInventory(productId);
    }

    ProductDto getInventoryFallback(String productId) {
        LOG.warnf("InventoryService unavailable for product %s; returning fallback (stock 0, not available)", productId);
        return ProductDto.unavailable(productId);
    }
}
