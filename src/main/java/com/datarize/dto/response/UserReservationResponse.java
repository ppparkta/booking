package com.datarize.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record UserReservationResponse(
        Long reservationId,
        String showTitle,
        LocalDateTime showDateTime,
        List<SeatSimpleResponse> seats
) {
}
