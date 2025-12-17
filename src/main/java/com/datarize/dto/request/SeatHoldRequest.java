package com.datarize.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "좌석 임시 배정 요청")
public record SeatHoldRequest(

        @Schema(description = "사용자 ID", example = "3")
        Long userId,

        @Schema(description = "선택한 좌석 ID 목록 (일반석 1개 / 커플석 2개)")
        List<Long> seatIds
) {
}
