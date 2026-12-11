package org.ifg.id.orderservice.exception;


public class InventoryUnavailableException extends RuntimeException {

    private final int status;

    public InventoryUnavailableException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
