package com.datarize.dto.response;

import com.datarize.domain.ReservationStatus;
import java.time.LocalDateTime;
import java.util.List;

public record UserReservationResponse(
        Long reservationId,
        String showTitle,
        LocalDateTime showDateTime,
        ReservationStatus status,
        List<SeatSimpleResponse> seats
) {
}
