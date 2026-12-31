package com.melodia.admin.dto;

/** PENDING is waiting for the payment provider. A refunded payment changes from SUCCEEDED to REFUNDED. */
public enum PaymentStatus {
    PENDING, SUCCEEDED, FAILED, REFUNDED
}
