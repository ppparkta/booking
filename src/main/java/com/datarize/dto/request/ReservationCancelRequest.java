package com.datarize.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "예약 취소 요청")
public record ReservationCancelRequest(

        @Schema(description = "사용자 ID", example = "3")
        Long userId
) {
}
