package com.datarize.service.payment;

import org.springframework.stereotype.Component;

@Component
public class MockPaymentProcessor implements PaymentProcessor {

    @Override
    public PaymentResult pay(PaymentRequest request) {
        return PaymentResult.successPay();
    }
}
