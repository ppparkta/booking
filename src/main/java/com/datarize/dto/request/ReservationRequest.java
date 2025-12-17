package com.datarize.dto.request;

import com.datarize.domain.CardCompany;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "예약 확정 요청")
public record ReservationRequest(

        @Schema(description = "사용자 ID", example = "3")
        Long userId,

        @Schema(description = "공연 회차 ID", example = "3")
        Long scheduleId,

        @Schema(description = "카드사 ()", example = "")
        CardCompany cardCompany
) {
}
