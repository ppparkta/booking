package com.datarize.dto.request;

import com.datarize.domain.CardCompany;

public record ReservationRequest(
        Long userId,
        Long scheduleId,
        CardCompany cardCompany
) {
}
