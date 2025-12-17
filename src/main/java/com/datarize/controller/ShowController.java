package com.datarize.controller;

import com.datarize.dto.request.SeatHoldRequest;
import com.datarize.dto.response.SeatDetailResponse;
import com.datarize.service.SeatHoldService;
import com.datarize.service.SeatQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Seat API", description = "공연 별 좌석 정보 조회 및 임시예약")
@RestController
@RequestMapping("/api/shows")
public class ShowController {

    private final SeatQueryService seatQueryService;
    private final SeatHoldService seatHoldService;

    public ShowController(SeatQueryService seatQueryService, SeatHoldService seatHoldService) {
        this.seatQueryService = seatQueryService;
        this.seatHoldService = seatHoldService;
    }

    @Operation(
            summary = "좌석 임시 배정", description = "사용자가 좌석을 임시 배정(HOLD)합니다.",
            responses = {
                    @ApiResponse(responseCode = "204", description = "좌석 임시 배정 성공"),
                    @ApiResponse(responseCode = "400", description = "잘못된 요청 (좌석 개수 초과, 커플석 규칙 위반 등)",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "404", description = "존재하지 않는 회차 또는 사용자",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "409", description = "이미 선택된 좌석 포함",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                    @ApiResponse(responseCode = "500", description = "서버 내부 오류",
                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
            }
    )
    @PostMapping("/{scheduleId}/seats/hold")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void hold(

            @Parameter(description = "공연 회차 ID", example = "1", required = true)
            @PathVariable Long scheduleId,

            @RequestBody SeatHoldRequest request
    ) {
        seatHoldService.hold(scheduleId, request);
    }

    @Operation(summary = "회차별 좌석 조회", description = " 특정 공연 회차(scheduleId)에 대한 전체 좌석 목록을 조회합니다.",
            responses = {
                    @ApiResponse(responseCode = "200", description = "좌석 조회 성공"),
                    @ApiResponse(responseCode = "404", description = "존재하지 않는 회차 ID")
            }
    )
    @GetMapping("/{scheduleId}/seats")
    public List<SeatDetailResponse> getSeats(

            @Parameter(description = "공연 회차 ID", example = "1", required = true)
            @PathVariable Long scheduleId
    ) {
        return seatQueryService.getSeats(scheduleId);
    }
}
