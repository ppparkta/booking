package com.datarize.service.payment;

public record PaymentResult(
        boolean success,
        String failureReason
) {

    public static PaymentResult successPay() {
        return new PaymentResult(true, null);
    }

    public static PaymentResult failPay(String reason) {
        return new PaymentResult(false, reason);
    }
}