package com.datarize.service.payment;

public interface PaymentProcessor {

    PaymentResult pay(PaymentRequest request);
}
