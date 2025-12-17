package com.datarize.service.payment;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class FakePaymentProcessor implements PaymentProcessor {

    public boolean called = false;
    private PaymentResult result = PaymentResult.successPay();

    public void willReturn(PaymentResult result) {
        this.result = result;
    }

    public void reset() {
        this.called = false;
        this.result = PaymentResult.successPay();
    }

    @Override
    public PaymentResult pay(PaymentRequest request) {
        this.called = true;
        return result;
    }
}
