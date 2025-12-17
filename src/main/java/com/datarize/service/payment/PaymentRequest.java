package com.datarize.service.payment;

import com.datarize.domain.CardCompany;

public record PaymentRequest(
        Long userId,
        int price,
        CardCompany cardCompany
) {
}
