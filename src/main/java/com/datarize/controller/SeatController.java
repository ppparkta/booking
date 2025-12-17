package com.datarize.controller;

import com.datarize.dto.response.SeatDetailResponse;
import com.datarize.service.SeatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Seat API", description = "공연 별 좌석 정보 조회")
@RestController
@RequestMapping("/api/shows")
public class SeatController {

    private final SeatService seatService;

    public SeatController(SeatService seatService) {
        this.seatService = seatService;
    }

    @Operation(summary = "회차별 좌석 조회", description = " 특정 공연 회차(scheduleId)에 대한 전체 좌석 목록을 조회합니다.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "좌석 조회 성공"),
                    @ApiResponse(responseCode = "404", description = "존재하지 않는 회차 ID")
            }
    )
    @GetMapping("/{scheduleId}/seats")
    public List<SeatDetailResponse> getSeats(
            @Parameter(
                    description = "공연 회차 ID",
                    example = "1",
                    required = true
            )
            @PathVariable Long scheduleId
    ) {
        return seatService.getSeats(scheduleId);
    }
}
