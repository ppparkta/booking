package com.datarize.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "좌석 상세 정보 응답")
public record SeatDetailResponse(

        @Schema(description = "좌석 ID", example = "15")
        Long seatId,

        @Schema(description = "좌석 행 번호", example = "3")
        int row,

        @Schema(description = "좌석 열 번호", example = "12")
        int column,

        @Schema(description = "좌석 등급 (VIP, R, S, A)", example = "VIP")
        String grade,

        @Schema(description = "좌석 유형 (NORMAL, COUPLE)", example = "COUPLE")
        String type,

        @Schema(description = "좌석 가격", example = "150000")
        int price,

        @Schema(description = "좌석 상태 (AVAILABLE, HOLD, RESERVED)", example = "AVAILABLE")
        String status
) {
}
