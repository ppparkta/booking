package com.datarize.dto.response;

import com.datarize.domain.seat.SeatGrade;
import com.datarize.domain.seat.SeatType;

public record SeatSimpleResponse(
        int row,
        int col,
        SeatGrade grade,
        SeatType type
) {
}
