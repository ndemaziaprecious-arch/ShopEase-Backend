package com.commerce.backend.payment.entity;

public enum PaymentStatus {

    INITIATED,
    PENDING,
    SUCCESSFUL,
    FAILED,
    CANCELLED;

    public boolean canTransitionTo(PaymentStatus newStatus) {

        if (newStatus == null) {
            return false;
        }

        // Allow the same status to be reported again.
        if (this == newStatus) {
            return true;
        }

        return switch (this) {

            case INITIATED ->
                    newStatus == PENDING
                    || newStatus == SUCCESSFUL
                    || newStatus == FAILED
                    || newStatus == CANCELLED;

            case PENDING ->
                    newStatus == SUCCESSFUL
                    || newStatus == FAILED
                    || newStatus == CANCELLED;

            case SUCCESSFUL, FAILED, CANCELLED -> false;
        };
    }
}