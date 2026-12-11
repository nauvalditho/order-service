package org.ifg.id.orderservice.exception;


public class InventoryClientException extends RuntimeException {

    private final int status;

    public InventoryClientException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
