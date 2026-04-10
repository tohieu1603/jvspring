package com.example.payment_service.exception;

public class PaymentAccessDeniedException extends RuntimeException {

    public PaymentAccessDeniedException(Long paymentId) {
        super("Access denied to payment: " + paymentId);
    }
}
